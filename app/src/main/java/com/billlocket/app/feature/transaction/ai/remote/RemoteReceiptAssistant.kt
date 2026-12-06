package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import android.util.Log
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.feature.transaction.ai.ReceiptAnalysis
import com.billlocket.app.feature.transaction.ai.ReceiptAssistant
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sends the primary photo of an expense draft to the BillLocket AI service.
 *
 * The photo is decoded and re-encoded on the device first: staged captures still carry EXIF
 * (including GPS), and the re-encoded image carries none. Results are cached per image key so
 * recomposition, reordering or returning to the editor never uploads the same photo twice.
 */
@Singleton
class RemoteReceiptAssistant @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: AiServiceSettingsStore,
    private val http: AiServiceHttpClient,
    private val imagePreparer: ReceiptImagePreparer,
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
        val settings = settingsStore.settings.value
        if (!settings.enabled) return ReceiptAnalysis.Failed(ReceiptFailure.DISABLED)
        val token = settingsStore.token()
        if (settings.baseUrl.isBlank() || token == null) return ReceiptAnalysis.Failed(ReceiptFailure.NOT_CONFIGURED)

        val expenseCategories = categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
        val cacheKey = imageKey + "|" + expenseCategories.joinToString(",") { it.id.value }
        cacheLock.withLock { cache[cacheKey] }?.let { return it }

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
                MultipartPart.Field("locale", localeTag()),
            ),
        )
        receiptFailureFor(result)?.let { return ReceiptAnalysis.Failed(it) }
        val body = (result as AiHttpResult.Ok).body
        val suggestion = ReceiptResponseParser.parse(body, expenseCategories.mapTo(HashSet()) { it.id.value })
            ?: return ReceiptAnalysis.Failed(ReceiptFailure.SERVER)
        return ReceiptAnalysis.Success(suggestion).also { success -> cacheLock.withLock { cache[cacheKey] = success } }
    }

    private fun localeTag(): String =
        if (context.resources.configuration.locales[0].language == "en") "en-US" else "vi-VN"

    private companion object {
        const val TAG = "ReceiptAssistant"
        const val CACHE_SIZE = 20
    }
}
