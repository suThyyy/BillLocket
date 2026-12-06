package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.feature.transaction.ai.ReceiptAnalysis
import com.billlocket.app.feature.transaction.ai.ReceiptAssistant
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sends the primary photo of an expense draft to the BillLocket AI service.
 *
 * The photo is decoded and re-encoded on the device first: staged captures still carry EXIF
 * (including GPS), and the re-encoded image carries none. Results are cached in RAM (legacy)
 * and optionally on disk by source-image SHA-256 ([PerfFlags.aiPersistentCache]) so reopening
 * the same photo across app restarts skips both decoding and the network call.
 */
@Singleton
class RemoteReceiptAssistant @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: AiServiceSettingsStore,
    private val http: AiServiceHttpClient,
    private val imagePreparer: ReceiptImagePreparer,
    private val persistentCache: PersistentAiResultCache,
) : ReceiptAssistant {
    private val cacheLock = Mutex()
    private val cache = object : LinkedHashMap<String, ReceiptAnalysis.Success>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ReceiptAnalysis.Success>) = size > CACHE_SIZE
    }

    override suspend fun isAvailable(): Boolean = settingsStore.settings.value.let { it.enabled && it.isConfigured }

    override suspend fun analyze(imageKey: String, imageUri: String, categories: List<Category>): ReceiptAnalysis =
        try {
            analyzeOrFail(imageKey, imageUri, categories).also { result ->
                if (result is ReceiptAnalysis.Failed) Log.w(TAG, "receipt analysis failed: ${result.failure}")
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // Only the exception type is logged: never the photo, token or server answer.
            Log.w(TAG, "receipt analysis error: ${error.javaClass.simpleName}")
            ReceiptAnalysis.Failed(ReceiptFailure.SERVER)
        }

    private suspend fun analyzeOrFail(imageKey: String, imageUri: String, categories: List<Category>): ReceiptAnalysis {
        val startedNanos = System.nanoTime()
        val settings = settingsStore.settings.value
        if (!settings.enabled) return ReceiptAnalysis.Failed(ReceiptFailure.DISABLED)
        val token = settingsStore.token()
        if (settings.baseUrl.isBlank() || token == null) return ReceiptAnalysis.Failed(ReceiptFailure.NOT_CONFIGURED)

        val expenseCategories = categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
        val sortedIds = expenseCategories.map { it.id.value }.sorted()
        val knownIds = sortedIds.toHashSet()
        val locale = localeTag()
        val ramKey = imageKey + "|" + sortedIds.joinToString(",")
        cacheLock.withLock { cache[ramKey] }?.let { hit ->
            val ms = (System.nanoTime() - startedNanos) / 1_000_000
            PerfStats.record("ai.receiptCache", "RAM_HIT", ms, 1)
            return hit
        }

        val useDiskCache = PerfFlags.aiPersistentCache
        val diskKey = if (useDiskCache) computeDiskKey(imageUri, sortedIds, locale) else null
        if (diskKey != null) {
            persistentCache.get(diskKey, knownIds)?.let { cached ->
                val success = ReceiptAnalysis.Success(cached)
                cacheLock.withLock { cache[ramKey] = success }
                val ms = (System.nanoTime() - startedNanos) / 1_000_000
                PerfStats.record("ai.receiptCache", "MỚI(DISK_HIT)", ms, 1)
                return success
            }
        }

        val prepared = imagePreparer.prepare(imageUri) ?: return ReceiptAnalysis.Failed(ReceiptFailure.IMAGE_UNREADABLE)
        val categoriesJson = JSONArray().apply {
            expenseCategories.forEach { category ->
                put(JSONObject().put("id", category.id.value).put("name", category.name).put("type", "EXPENSE"))
            }
        }.toString()
        val result = http.postMultipart(
            url = "${settings.baseUrl}/v1/receipts/extract",
            token = token,
            parts = listOf(
                MultipartPart.File("image", prepared.fileName, prepared.mimeType, prepared.bytes),
                MultipartPart.Field("categories", categoriesJson),
                MultipartPart.Field("locale", locale),
            ),
        )
        receiptFailureFor(result)?.let { return ReceiptAnalysis.Failed(it) }
        val body = (result as AiHttpResult.Ok).body
        val suggestion = ReceiptResponseParser.parse(body, knownIds)
            ?: return ReceiptAnalysis.Failed(ReceiptFailure.SERVER)
        val success = ReceiptAnalysis.Success(suggestion)
        cacheLock.withLock { cache[ramKey] = success }
        if (diskKey != null) {
            persistentCache.put(diskKey, suggestion)
        }
        val ms = (System.nanoTime() - startedNanos) / 1_000_000
        PerfStats.record("ai.receiptCache", if (useDiskCache) "MỚI(MISS)" else "CŨ(MISS)", ms, 1)
        return success
    }

    private suspend fun computeDiskKey(
        imageUri: String,
        sortedCategoryIds: List<String>,
        locale: String,
    ): String? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(imageUri).takeIf { it.scheme != null } ?: Uri.fromFile(File(imageUri)) }
            .getOrNull() ?: return@withContext null
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PersistentAiResultCache.computeKey(stream, sortedCategoryIds, locale)
            }
        }.getOrNull()
    }

    private fun localeTag(): String =
        if (context.resources.configuration.locales[0].language == "en") "en-US" else "vi-VN"

    private companion object {
        const val TAG = "ReceiptAssistant"
        const val CACHE_SIZE = 20
    }
}
