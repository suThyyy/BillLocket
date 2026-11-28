package com.billlocket.app.feature.transaction.ai.remote

import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.feature.transaction.ai.ReceiptAmountSource
import com.billlocket.app.feature.transaction.ai.ReceiptDocumentKind
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import com.billlocket.app.feature.transaction.ai.ReceiptSuggestion
import org.json.JSONException
import org.json.JSONObject

private const val MAX_AMOUNT = 1_000_000_000L
private const val NOTE_LIMIT = 60
private const val MERCHANT_LIMIT = 80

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
        )
    } catch (_: JSONException) {
        null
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
