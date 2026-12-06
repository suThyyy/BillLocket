package com.billlocket.app.feature.transaction.ai.remote

import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.feature.transaction.ai.ReceiptAdjustment
import com.billlocket.app.feature.transaction.ai.ReceiptAmountSource
import com.billlocket.app.feature.transaction.ai.ReceiptDocumentKind
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import com.billlocket.app.feature.transaction.ai.ReceiptLineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiServiceResponsesTest {
    private val food = "10000000-0000-4000-8000-000000000001"

    @Test
    fun `parses a computed receipt total`() {
        val body = """
            {"request_id":"r1","document_kind":"receipt","amount":16135100,"currency":"VND",
             "amount_source":"computed","needs_review":true,"warnings":["TOTAL_NOT_VISIBLE"],
             "merchant":null,"date":null,"category_id":"$food","note_suggestion":"Ăn hải sản",
             "scene":"receipt","items":[],"model":"qwen35-27b","latency_ms":29145}
        """.trimIndent()

        val suggestion = ReceiptResponseParser.parse(body, setOf(food))!!

        assertEquals(ReceiptDocumentKind.RECEIPT, suggestion.documentKind)
        assertEquals(16_135_100L, suggestion.amount)
        assertEquals(ReceiptAmountSource.COMPUTED, suggestion.amountSource)
        assertTrue(suggestion.needsReview)
        assertEquals(listOf("TOTAL_NOT_VISIBLE"), suggestion.warnings)
        assertEquals(CategoryId(food), suggestion.categoryId)
        assertEquals("Ăn hải sản", suggestion.noteSuggestion)
        assertNull(suggestion.merchant)
    }

    @Test
    fun `non receipt photo keeps category and note but never an amount`() {
        val body = """{"document_kind":"other","amount":50000,"amount_source":"printed","needs_review":false,
            "category_id":"$food","note_suggestion":"Phở bò tái"}"""

        val suggestion = ReceiptResponseParser.parse(body, setOf(food))!!

        assertNull(suggestion.amount)
        assertNull(suggestion.amountSource)
        assertFalse(suggestion.needsReview)
        assertEquals("Phở bò tái", suggestion.noteSuggestion)
    }

    @Test
    fun `drops unknown categories, bad amounts and multi-line text`() {
        val body = """{"document_kind":"receipt","amount":5000000000,"category_id":"made-up",
            "note_suggestion":"  Bún\n chả  ","merchant":"null"}"""

        val suggestion = ReceiptResponseParser.parse(body, setOf(food))!!

        assertNull(suggestion.amount)
        assertNull(suggestion.categoryId)
        assertEquals("Bún chả", suggestion.noteSuggestion)
    }

    @Test
    fun `missing review flag means review`() {
        val suggestion = ReceiptResponseParser.parse("""{"document_kind":"transfer","amount":2000000}""", emptySet())!!
        assertTrue(suggestion.needsReview)
    }

    @Test
    fun `invalid json gives null`() {
        assertNull(ReceiptResponseParser.parse("<html>502</html>", emptySet()))
    }

    @Test
    fun `parses full receipt with items, date, scene, discounts and surcharges`() {
        val body = """
            {
              "request_id":"r2",
              "document_kind":"receipt",
              "amount":586000,
              "currency":"VND",
              "amount_source":"printed",
              "needs_review":false,
              "warnings":[],
              "merchant":"Quán Hải Sản Biển Đông",
              "date":"2026-10-15",
              "category_id":"$food",
              "note_suggestion":"Ăn hải sản",
              "scene":"receipt",
              "items":[
                {"name":"Cua hoàng đế","quantity":2.03,"unit_price":250000,"line_total":507500},
                {"name":"  Nước\nsuối  ","quantity":2,"unit_price":15000,"line_total":null},
                {"name":"","quantity":1,"unit_price":10000,"line_total":10000}
              ],
              "discounts":[
                {"label":"Giảm thành viên","amount":20000},
                {"label":"Invalid zero","amount":0}
              ],
              "surcharges":[
                {"label":"VAT 8%","amount":48500},
                {"name":"Phí phục vụ","amount":20000}
              ]
            }
        """.trimIndent()

        val suggestion = ReceiptResponseParser.parse(body, setOf(food))!!

        assertEquals("2026-10-15", suggestion.date)
        assertEquals("receipt", suggestion.scene)
        assertEquals("Quán Hải Sản Biển Đông", suggestion.merchant)
        assertEquals(
            listOf(
                ReceiptLineItem("Cua hoàng đế", 2.03, 250_000L, 507_500L),
                ReceiptLineItem("Nước suối", 2.0, 15_000L, null),
            ),
            suggestion.items,
        )
        assertEquals(listOf(ReceiptAdjustment("Giảm thành viên", 20_000L)), suggestion.discounts)
        assertEquals(
            listOf(
                ReceiptAdjustment("VAT 8%", 48_500L),
                ReceiptAdjustment("Phí phục vụ", 20_000L),
            ),
            suggestion.surcharges,
        )

        val roundTrip = ReceiptResponseParser.parse(ReceiptResponseParser.toJson(suggestion), setOf(food))
        assertEquals(suggestion, roundTrip)
    }

    @Test
    fun `tolerates missing items, date, scene, discounts and surcharges`() {
        val body = """{"document_kind":"receipt","amount":75000,"amount_source":"printed","needs_review":false}"""
        val suggestion = ReceiptResponseParser.parse(body, setOf(food))!!

        assertNull(suggestion.date)
        assertNull(suggestion.scene)
        assertTrue(suggestion.items.isEmpty())
        assertTrue(suggestion.discounts.isEmpty())
        assertTrue(suggestion.surcharges.isEmpty())
    }

    @Test
    fun `health check interpretation`() {
        fun ok(body: String) = interpretHealth(AiHttpResult.Ok(body))
        assertEquals(HealthCheck.OK, ok("""{"status":"ok","upstream":"ok","auth":"ok"}"""))
        assertEquals(HealthCheck.MODELS_DOWN, ok("""{"status":"ok","upstream":"degraded","auth":"ok"}"""))
        assertEquals(HealthCheck.INVALID_TOKEN, ok("""{"status":"ok","upstream":"ok","auth":"invalid"}"""))
        assertEquals(HealthCheck.UNREACHABLE, interpretHealth(AiHttpResult.Network(cleartextBlocked = false)))
        assertEquals(HealthCheck.CLEARTEXT_BLOCKED, interpretHealth(AiHttpResult.Network(cleartextBlocked = true)))
        assertEquals(HealthCheck.UNREACHABLE, interpretHealth(AiHttpResult.Error(502, null)))
    }

    @Test
    fun `http failures map to receipt failures`() {
        assertNull(receiptFailureFor(AiHttpResult.Ok("{}")))
        assertEquals(ReceiptFailure.UNAUTHORIZED, receiptFailureFor(AiHttpResult.Error(401, "UNAUTHORIZED")))
        assertEquals(ReceiptFailure.BUSY, receiptFailureFor(AiHttpResult.Error(429, "BUSY")))
        assertEquals(ReceiptFailure.IMAGE_TOO_LARGE, receiptFailureFor(AiHttpResult.Error(413, "IMAGE_TOO_LARGE")))
        assertEquals(ReceiptFailure.INVALID_IMAGE, receiptFailureFor(AiHttpResult.Error(400, "INVALID_IMAGE")))
        assertEquals(ReceiptFailure.SERVER, receiptFailureFor(AiHttpResult.Error(400, "INVALID_REQUEST")))
        assertEquals(ReceiptFailure.SERVER, receiptFailureFor(AiHttpResult.Error(504, "UPSTREAM_TIMEOUT")))
        assertEquals(ReceiptFailure.CLEARTEXT_BLOCKED, receiptFailureFor(AiHttpResult.Network(cleartextBlocked = true)))
        assertEquals(ReceiptFailure.NETWORK, receiptFailureFor(AiHttpResult.Network(cleartextBlocked = false)))
    }

    @Test
    fun `base url validation`() {
        assertTrue(isValidBaseUrl("https://ai.billlocket.internal:8443"))
        assertTrue(isValidBaseUrl(" http://10.0.2.2:8100/ "))
        assertFalse(isValidBaseUrl("ai.billlocket.internal"))
        assertFalse(isValidBaseUrl("ftp://host"))
        assertFalse(isValidBaseUrl("https://host/path?x=1"))
        assertFalse(isValidBaseUrl(""))
        assertEquals("http://10.0.2.2:8100", normalizeBaseUrl(" http://10.0.2.2:8100/ "))
    }

    @Test
    fun `multipart body layout`() {
        val body = buildMultipartBody(
            "B",
            listOf(
                MultipartPart.Field("locale", "vi-VN"),
                MultipartPart.File("image", "photo.jpg", "image/jpeg", byteArrayOf(1, 2, 3)),
            ),
        )
        val expected = "--B\r\n" +
            "Content-Disposition: form-data; name=\"locale\"\r\n" +
            "Content-Type: text/plain; charset=UTF-8\r\n\r\n" +
            "vi-VN\r\n" +
            "--B\r\n" +
            "Content-Disposition: form-data; name=\"image\"; filename=\"photo.jpg\"\r\n" +
            "Content-Type: image/jpeg\r\n\r\n"
        val prefix = expected.toByteArray(Charsets.UTF_8)
        assertEquals(expected, String(body.copyOfRange(0, prefix.size), Charsets.UTF_8))
        assertEquals(listOf<Byte>(1, 2, 3), body.copyOfRange(prefix.size, prefix.size + 3).toList())
        assertEquals("\r\n--B--\r\n", String(body.copyOfRange(prefix.size + 3, body.size), Charsets.UTF_8))
    }
}
