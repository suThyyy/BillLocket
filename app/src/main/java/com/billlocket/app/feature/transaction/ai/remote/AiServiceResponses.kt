package com.billlocket.app.feature.transaction.ai.remote

import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.feature.transaction.ai.ReceiptAdjustment
import com.billlocket.app.feature.transaction.ai.ReceiptAmountSource
import com.billlocket.app.feature.transaction.ai.ReceiptDocumentKind
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import com.billlocket.app.feature.transaction.ai.ReceiptLineItem
import com.billlocket.app.feature.transaction.ai.ReceiptSuggestion
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val MAX_AMOUNT = 1_000_000_000L
private const val NOTE_LIMIT = 60
private const val MERCHANT_LIMIT = 80
private const val ITEM_NAME_LIMIT = 120
private const val ADJUSTMENT_LABEL_LIMIT = 80
private const val DATE_LIMIT = 32
private const val SCENE_LIMIT = 40

/** Parses `POST /v1/receipts/extract`. Unknown categories and out-of-range amounts are dropped. */
object ReceiptResponseParser {
    fun parse(body: String, knownCategoryIds: Set<String>): ReceiptSuggestion? = try {
        val json = JSONObject(body)
        val kind = when (json.stringOrNull("document_kind")) {
            "receipt" -> ReceiptDocumentKind.RECEIPT
            "transfer" -> ReceiptDocumentKind.TRANSFER
            else -> ReceiptDocumentKind.OTHER
        }
        val amount = if (kind == ReceiptDocumentKind.OTHER || json.isNull("amount")) {
            null
        } else {
            json.optLong("amount", -1L).takeIf { it in 1..MAX_AMOUNT }
        }
        val source = when (json.stringOrNull("amount_source")) {
            "printed" -> ReceiptAmountSource.PRINTED
            "computed" -> ReceiptAmountSource.COMPUTED
            "transfer" -> ReceiptAmountSource.TRANSFER
            else -> null
        }
        val warnings = json.optJSONArray("warnings")?.let { array ->
            (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf(String::isNotBlank) }
        }.orEmpty()
        val items = parseItems(json.optJSONArray("items"))
        val discounts = parseAdjustments(json.optJSONArray("discounts"))
        val surcharges = parseAdjustments(json.optJSONArray("surcharges"))
        ReceiptSuggestion(
            documentKind = kind,
            amount = amount,
            amountSource = source.takeIf { amount != null },
            // Missing flag means we cannot tell, so ask the user to check.
            needsReview = amount != null && json.optBoolean("needs_review", true),
            warnings = warnings,
            categoryId = json.stringOrNull("category_id")?.takeIf { it in knownCategoryIds }?.let(::CategoryId),
            noteSuggestion = json.stringOrNull("note_suggestion")?.singleLine(NOTE_LIMIT),
            merchant = json.stringOrNull("merchant")?.singleLine(MERCHANT_LIMIT),
            date = json.stringOrNull("date")?.singleLine(DATE_LIMIT),
            scene = json.stringOrNull("scene")?.singleLine(SCENE_LIMIT),
            items = items,
            discounts = discounts,
            surcharges = surcharges,
        )
    } catch (_: JSONException) {
        null
    }

    fun toJson(suggestion: ReceiptSuggestion): String = JSONObject().apply {
        put(
            "document_kind",
            when (suggestion.documentKind) {
                ReceiptDocumentKind.RECEIPT -> "receipt"
                ReceiptDocumentKind.TRANSFER -> "transfer"
                ReceiptDocumentKind.OTHER -> "other"
            },
        )
        put("amount", suggestion.amount ?: JSONObject.NULL)
        put(
            "amount_source",
            when (suggestion.amountSource) {
                ReceiptAmountSource.PRINTED -> "printed"
                ReceiptAmountSource.COMPUTED -> "computed"
                ReceiptAmountSource.TRANSFER -> "transfer"
                null -> JSONObject.NULL
            },
        )
        put("needs_review", suggestion.needsReview)
        put("warnings", JSONArray(suggestion.warnings))
        put("category_id", suggestion.categoryId?.value ?: JSONObject.NULL)
        put("note_suggestion", suggestion.noteSuggestion ?: JSONObject.NULL)
        put("merchant", suggestion.merchant ?: JSONObject.NULL)
        put("date", suggestion.date ?: JSONObject.NULL)
        put("scene", suggestion.scene ?: JSONObject.NULL)
        put(
            "items",
            JSONArray().apply {
                suggestion.items.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("name", item.name)
                            put("quantity", item.quantity ?: JSONObject.NULL)
                            put("unit_price", item.unitPrice ?: JSONObject.NULL)
                            put("line_total", item.lineTotal ?: JSONObject.NULL)
                        },
                    )
                }
            },
        )
        put("discounts", adjustmentsToJson(suggestion.discounts))
        put("surcharges", adjustmentsToJson(suggestion.surcharges))
    }.toString()

    private fun parseItems(array: JSONArray?): List<ReceiptLineItem> {
        if (array == null) return emptyList()
        val result = ArrayList<ReceiptLineItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.stringOrNull("name")?.singleLine(ITEM_NAME_LIMIT) ?: continue
            val quantity = obj.positiveDoubleOrNull("quantity")
            val unitPrice = obj.nonNegativeLongOrNull("unit_price")
            val lineTotal = obj.nonNegativeLongOrNull("line_total")
            result += ReceiptLineItem(name = name, quantity = quantity, unitPrice = unitPrice, lineTotal = lineTotal)
        }
        return result
    }

    private fun parseAdjustments(array: JSONArray?): List<ReceiptAdjustment> {
        if (array == null) return emptyList()
        val result = ArrayList<ReceiptAdjustment>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val amount = obj.nonNegativeLongOrNull("amount")?.takeIf { it > 0L } ?: continue
            val label = (obj.stringOrNull("label") ?: obj.stringOrNull("name"))?.singleLine(ADJUSTMENT_LABEL_LIMIT)
            result += ReceiptAdjustment(label = label, amount = amount)
        }
        return result
    }

    private fun adjustmentsToJson(items: List<ReceiptAdjustment>): JSONArray = JSONArray().apply {
        items.forEach { adj ->
            put(
                JSONObject().apply {
                    put("label", adj.label ?: JSONObject.NULL)
                    put("amount", adj.amount)
                },
            )
        }
    }

    private fun JSONObject.positiveDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) as? Number ?: return null
        val value = raw.toDouble()
        return value.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun JSONObject.nonNegativeLongOrNull(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) as? Number ?: return null
        val d = raw.toDouble()
        if (!d.isFinite() || d < 0.0 || d > MAX_AMOUNT.toDouble()) return null
        return raw.toLong().takeIf { it in 0L..MAX_AMOUNT }
    }
}

enum class HealthCheck { OK, MODELS_DOWN, INVALID_TOKEN, UNREACHABLE, CLEARTEXT_BLOCKED }

/** Interprets `GET /healthz` sent with the device token. */
fun interpretHealth(result: AiHttpResult): HealthCheck = when (result) {
    is AiHttpResult.Network -> if (result.cleartextBlocked) HealthCheck.CLEARTEXT_BLOCKED else HealthCheck.UNREACHABLE
    is AiHttpResult.Error -> HealthCheck.UNREACHABLE
    is AiHttpResult.Ok -> try {
        val json = JSONObject(result.body)
        when {
            json.stringOrNull("auth") != "ok" -> HealthCheck.INVALID_TOKEN
            json.stringOrNull("upstream") != "ok" -> HealthCheck.MODELS_DOWN
            else -> HealthCheck.OK
        }
    } catch (_: JSONException) {
        HealthCheck.UNREACHABLE
    }
}

fun receiptFailureFor(result: AiHttpResult): ReceiptFailure? = when (result) {
    is AiHttpResult.Ok -> null
    is AiHttpResult.Network -> if (result.cleartextBlocked) ReceiptFailure.CLEARTEXT_BLOCKED else ReceiptFailure.NETWORK
    is AiHttpResult.Error -> when (result.status) {
        401 -> ReceiptFailure.UNAUTHORIZED
        413 -> ReceiptFailure.IMAGE_TOO_LARGE
        429 -> ReceiptFailure.BUSY
        400 -> if (result.code == "INVALID_IMAGE") ReceiptFailure.INVALID_IMAGE else ReceiptFailure.SERVER
        else -> ReceiptFailure.SERVER
    }
}

internal fun JSONObject.stringOrNull(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).trim().ifBlank { null }

internal fun String.singleLine(limit: Int): String? =
    split(Regex("\\s+")).filter(String::isNotEmpty).joinToString(" ").take(limit).trim().ifBlank { null }
