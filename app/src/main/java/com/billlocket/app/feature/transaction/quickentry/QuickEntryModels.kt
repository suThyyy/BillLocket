package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.Account
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.feature.transaction.ai.ReceiptFailure
import java.time.LocalDate

/** What the AI service understood from a sentence (`POST /v1/entries/parse`). Null = not sure. */
data class QuickEntryParse(
    val type: TransactionType?,
    val amount: Long?,
    val categoryId: CategoryId?,
    val accountId: AccountId?,
    val date: LocalDate?,
    val note: String?,
    val warnings: List<String> = emptyList(),
)

sealed interface QuickEntryAnalysis {
    data class Success(val parse: QuickEntryParse) : QuickEntryAnalysis
    data class Failed(val failure: ReceiptFailure) : QuickEntryAnalysis
}

interface QuickEntryAssistant {
    suspend fun isAvailable(): Boolean

    suspend fun parse(
        text: String,
        today: LocalDate,
        zoneId: String,
        categories: List<Category>,
        accounts: List<Account>,
    ): QuickEntryAnalysis
}

enum class QuickEntryField { TYPE, AMOUNT, CATEGORY, ACCOUNT, DATE, NOTE }

enum class QuickEntrySource { NOTE, VOICE }

sealed interface QuickEntryState {
    data object Idle : QuickEntryState
    data class Parsing(val text: String) : QuickEntryState

    /**
     * Fields were filled from a sentence. [canUndo] turns false once the user edits the form,
     * so undo never throws away their own changes.
     */
    data class Applied(
        val filled: Set<QuickEntryField>,
        val usedServer: Boolean,
        val amountMismatch: Boolean = false,
        val failure: ReceiptFailure? = null,
        val canUndo: Boolean = true,
    ) : QuickEntryState
}

/** The fields to write into the editor after merging rules and the service. */
data class QuickEntryFill(
    val type: TransactionType?,
    val amount: Long?,
    val categoryId: CategoryId?,
    val accountId: AccountId?,
    val date: LocalDate?,
    val note: String?,
    val amountMismatch: Boolean,
)

/**
 * docs/06-ky-thuat/20 §3.3: amount and date from the rules win when found; the service supplies the rest.
 * Category and account must exist, be active and (for category) match the final type.
 */
fun mergeQuickEntry(
    text: String,
    today: LocalDate,
    server: QuickEntryParse?,
    categories: List<Category>,
    accounts: List<Account>,
): QuickEntryFill {
    val ruleAmount = QuickEntryRules.amount(text)
    val ruleDate = QuickEntryRules.date(text, today)
    val type = server?.type ?: QuickEntryRules.type(text)
    val amount = ruleAmount ?: server?.amount?.takeIf { it in 1..QuickEntryRules.MAX_AMOUNT }
    val date = (ruleDate ?: server?.date)?.takeIf { !it.isAfter(today) }
    val category = server?.categoryId?.let { id ->
        categories.firstOrNull { it.id == id && !it.isArchived && (type == null || it.type == type) }
    }
    val account = server?.accountId?.let { id -> accounts.firstOrNull { it.id == id && !it.isArchived } }
    return QuickEntryFill(
        type = type ?: category?.type,
        amount = amount,
        categoryId = category?.id,
        accountId = account?.id,
        date = date,
        note = server?.note,
        amountMismatch = ruleAmount != null && server?.amount != null && server.amount != ruleAmount,
    )
}
