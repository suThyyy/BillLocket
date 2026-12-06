package com.billlocket.app.feature.transaction.ai.remote

import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.feature.transaction.ai.ReceiptAdjustment
import com.billlocket.app.feature.transaction.ai.ReceiptAmountSource
import com.billlocket.app.feature.transaction.ai.ReceiptDocumentKind
import com.billlocket.app.feature.transaction.ai.ReceiptLineItem
import com.billlocket.app.feature.transaction.ai.ReceiptSuggestion
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class PersistentAiResultCacheTest {
    private lateinit var tempDir: File
    private var clock = 1_000_000L

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("ai-cache-test").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    private fun sample(amount: Long = 175_000L, catId: String = "cat-food") = ReceiptSuggestion(
        documentKind = ReceiptDocumentKind.RECEIPT,
        amount = amount,
        amountSource = ReceiptAmountSource.PRINTED,
        needsReview = false,
        warnings = emptyList(),
        categoryId = CategoryId(catId),
        noteSuggestion = "Cơm tấm",
        merchant = "Quán A",
        date = "2026-10-15",
        scene = "receipt",
        items = listOf(ReceiptLineItem("Cơm sườn", 2.0, 50_000L, 100_000L)),
        discounts = listOf(ReceiptAdjustment("Voucher", 10_000L)),
        surcharges = listOf(ReceiptAdjustment("VAT", 5_000L)),
    )

    @Test
    fun `persists across cache instances simulating app restart`() = runTest {
        val key = PersistentAiResultCache.computeKey(
            ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)),
            listOf("cat-food", "cat-shop"),
            "vi-VN",
        )
        val firstInstance = PersistentAiResultCache(tempDir, nowMillis = { clock })
        firstInstance.put(key, sample())

        val secondInstance = PersistentAiResultCache(tempDir, nowMillis = { clock + 5_000 })
        val restored = secondInstance.get(key, setOf("cat-food", "cat-shop"))

        assertEquals(sample(), restored)
    }

    @Test
    fun `evicts least recently used entries by mtime when maxEntries exceeded`() = runTest {
        val cache = PersistentAiResultCache(tempDir, maxEntries = 2, nowMillis = { clock })
        val k1 = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1)), listOf("cat-food"), "vi-VN")
        val k2 = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(2)), listOf("cat-food"), "vi-VN")
        val k3 = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(3)), listOf("cat-food"), "vi-VN")

        clock = 1_000_000L
        cache.put(k1, sample(10_000L))
        clock = 2_000_000L
        cache.put(k2, sample(20_000L))
        // Touch k1 so k2 becomes the oldest (LRU).
        clock = 3_000_000L
        assertNotNull(cache.get(k1, setOf("cat-food")))
        clock = 4_000_000L
        cache.put(k3, sample(30_000L))

        assertNotNull(cache.get(k1, setOf("cat-food")))
        assertNull(cache.get(k2, setOf("cat-food")))
        assertNotNull(cache.get(k3, setOf("cat-food")))
    }

    @Test
    fun `corrupt file is deleted and treated as miss`() = runTest {
        val cache = PersistentAiResultCache(tempDir)
        val key = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(9)), listOf("cat-food"), "vi-VN")
        File(tempDir, "$key.json").writeText("{not valid json")

        assertNull(cache.get(key, setOf("cat-food")))
        assertEquals(false, File(tempDir, "$key.json").exists())
    }

    @Test
    fun `key changes when image bytes, categories or locale change`() {
        val kBase = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1, 2)), listOf("a", "b"), "vi-VN")
        val kSame = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1, 2)), listOf("a", "b"), "vi-VN")
        val kDiffImg = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1, 3)), listOf("a", "b"), "vi-VN")
        val kDiffCat = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1, 2)), listOf("a", "c"), "vi-VN")
        val kDiffLocale = PersistentAiResultCache.computeKey(ByteArrayInputStream(byteArrayOf(1, 2)), listOf("a", "b"), "en-US")

        assertEquals(kBase, kSame)
        assertNotEquals(kBase, kDiffImg)
        assertNotEquals(kBase, kDiffCat)
        assertNotEquals(kBase, kDiffLocale)
    }
}
