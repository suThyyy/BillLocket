package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import com.billlocket.app.feature.transaction.ai.ReceiptSuggestion
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Persistent disk cache for receipt analysis results under `cacheDir/ai-cache/` (N2).
 *
 * Keys hash the raw source image bytes + sorted category IDs + locale so a disk hit skips
 * image decoding, scaling, re-encoding and the network round-trip. Eviction is LRU by mtime.
 */
@Singleton
class PersistentAiResultCache(
    private val cacheDir: File,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(File(context.cacheDir, CACHE_DIR_NAME))

    private val lock = Mutex()

    suspend fun get(sha256Key: String, knownCategoryIds: Set<String>): ReceiptSuggestion? = withContext(Dispatchers.IO) {
        if (!isValidKey(sha256Key)) return@withContext null
        lock.withLock {
            val file = File(cacheDir, "$sha256Key$JSON_SUFFIX")
            if (!file.isFile) return@withLock null
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            if (text.isNullOrBlank()) {
                file.delete()
                return@withLock null
            }
            val parsed = ReceiptResponseParser.parse(text, knownCategoryIds)
            if (parsed == null) {
                file.delete()
                return@withLock null
            }
            file.setLastModified(nowMillis())
            parsed
        }
    }

    suspend fun put(sha256Key: String, suggestion: ReceiptSuggestion) = withContext(Dispatchers.IO) {
        if (!isValidKey(sha256Key)) return@withContext
        val payload = ReceiptResponseParser.toJson(suggestion)
        lock.withLock {
            if (!cacheDir.exists() && !cacheDir.mkdirs()) return@withLock
            val target = File(cacheDir, "$sha256Key$JSON_SUFFIX")
            val temp = File(cacheDir, "$sha256Key$TMP_SUFFIX")
            runCatching {
                temp.writeText(payload, Charsets.UTF_8)
                moveReplacing(temp, target)
                target.setLastModified(nowMillis())
            }.onFailure {
                temp.delete()
            }
            evictIfNeeded()
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        lock.withLock {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun evictIfNeeded() {
        val all = cacheDir.listFiles() ?: return
        val entries = mutableListOf<File>()
        for (file in all) {
            if (file.name.endsWith(TMP_SUFFIX)) {
                file.delete()
            } else if (file.isFile && file.name.endsWith(JSON_SUFFIX)) {
                entries += file
            }
        }
        var totalBytes = entries.sumOf(File::length)
        if (entries.size <= maxEntries && totalBytes <= maxTotalBytes) return
        entries.sortWith(compareBy<File> { it.lastModified() }.thenBy { it.name })
        var remaining = entries.size
        for (oldest in entries) {
            if (remaining <= maxEntries && totalBytes <= maxTotalBytes) break
            val size = oldest.length()
            if (oldest.delete()) {
                remaining--
                totalBytes -= size
            }
        }
    }

    private fun moveReplacing(source: File, target: File) {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        const val CACHE_DIR_NAME = "ai-cache"
        const val DEFAULT_MAX_ENTRIES = 100
        const val DEFAULT_MAX_TOTAL_BYTES = 2L * 1024 * 1024
        private const val JSON_SUFFIX = ".json"
        private const val TMP_SUFFIX = ".tmp"
        private const val KEY_VERSION = "v1"
        private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")

        fun isValidKey(key: String): Boolean = SHA256_REGEX.matches(key)

        /**
         * Hashes raw source image bytes + sorted active category IDs + locale.
         * Hashing the raw source avoids decoding/scaling when the result is already cached.
         */
        fun computeKey(
            sourceStream: InputStream,
            sortedCategoryIds: List<String>,
            locale: String,
        ): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = sourceStream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            val meta = "|$KEY_VERSION|locale=$locale|cats=${sortedCategoryIds.joinToString(",")}"
            digest.update(meta.toByteArray(Charsets.UTF_8))
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
