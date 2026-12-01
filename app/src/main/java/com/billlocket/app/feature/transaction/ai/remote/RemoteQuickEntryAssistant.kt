package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import android.util.Log
import com.billlocket.app.domain.model.Account
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import com.billlocket.app.feature.transaction.quickentry.QuickEntryAnalysis
import com.billlocket.app.feature.transaction.quickentry.QuickEntryAssistant
import com.billlocket.app.feature.transaction.quickentry.QuickEntryParse
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val MAX_TEXT = 300
private const val MAX_AMOUNT = 1_000_000_000L
private const val NOTE_LIMIT = 60

/**
 * Sends one sentence plus the names of active categories and accounts to the AI service
 * (docs/06-ky-thuat/20 §3.4). Never balances, history or other notes.
 */
@Singleton
class RemoteQuickEntryAssistant @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: AiServiceSettingsStore,
    private val http: AiServiceHttpClient,
) : QuickEntryAssistant {
    override suspend fun isAvailable(): Boolean = settingsStore.settings.value.let { it.entriesEnabled && it.isConfigured }

    override suspend fun parse(
        text: String,
        today: LocalDate,
        zoneId: String,
        categories: List<Category>,
        accounts: List<Account>,
    ): QuickEntryAnalysis {
        val settings = settingsStore.settings.value
        if (!settings.entriesEnabled) return QuickEntryAnalysis.Failed(ReceiptFailure.DISABLED)
        val token = settingsStore.token()
        if (settings.baseUrl.isBlank() || token == null) return QuickEntryAnalysis.Failed(ReceiptFailure.NOT_CONFIGURED)

        val activeCategories = categories.filterNot(Category::isArchived)
        val activeAccounts = accounts.filterNot(Account::isArchived)
        val body = JSONObject()
            .put("text", text.trim().take(MAX_TEXT))
            .put("locale", if (context.resources.configuration.locales[0].language == "en") "en-US" else "vi-VN")
            .put("today", today.toString())
            .put("timezone", zoneId)
            .put("categories", JSONArray().apply {
                activeCategories.forEach { put(JSONObject().put("id", it.id.value).put("name", it.name.take(60)).put("type", it.type.name)) }
            })
            .put("accounts", JSONArray().apply {
                activeAccounts.forEach { put(JSONObject().put("id", it.id.value).put("name", it.name.take(60))) }
            })
        val result = http.postJson("${settings.baseUrl}/v1/entries/parse", token, body.toString())
        receiptFailureFor(result)?.let { failure ->
            // Only the failure type is logged: never the sentence or the answer.
            Log.w(TAG, "quick entry failed: $failure")
            return QuickEntryAnalysis.Failed(failure)
        }
        val parse = QuickEntryResponseParser.parse(
            (result as AiHttpResult.Ok).body,
            activeCategories.mapTo(HashSet()) { it.id.value },
            activeAccounts.mapTo(HashSet()) { it.id.value },
            today,
        ) ?: return QuickEntryAnalysis.Failed(ReceiptFailure.SERVER)
        return QuickEntryAnalysis.Success(parse)
    }

    private companion object {
        const val TAG = "QuickEntryAssistant"
    }
}

/** Parses `POST /v1/entries/parse`. Unknown ids, future dates and out-of-range amounts become null. */
object QuickEntryResponseParser {
    fun parse(body: String, knownCategoryIds: Set<String>, knownAccountIds: Set<String>, today: LocalDate): QuickEntryParse? = try {
        val json = JSONObject(body)
        QuickEntryParse(
            type = when (json.stringOrNull("type")) {
                "EXPENSE" -> TransactionType.EXPENSE
                "INCOME" -> TransactionType.INCOME
                else -> null
            },
            amount = if (json.isNull("amount")) null else json.optLong("amount", -1L).takeIf { it in 1..MAX_AMOUNT },
            categoryId = json.stringOrNull("category_id")?.takeIf { it in knownCategoryIds }?.let(::CategoryId),
            accountId = json.stringOrNull("account_id")?.takeIf { it in knownAccountIds }?.let(::AccountId),
            date = json.stringOrNull("date")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.takeIf { !it.isAfter(today) },
            note = json.stringOrNull("note")?.singleLine(NOTE_LIMIT),
            warnings = json.optJSONArray("warnings")?.let { array ->
                (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf(String::isNotBlank) }
            }.orEmpty(),
        )
    } catch (_: JSONException) {
        null
    }
}
