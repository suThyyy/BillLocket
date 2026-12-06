package com.billlocket.app.feature.transaction.ai

import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.CategoryId

enum class ReceiptDocumentKind { RECEIPT, TRANSFER, OTHER }

enum class ReceiptAmountSource { PRINTED, COMPUTED, TRANSFER }

data class ReceiptLineItem(
    val name: String,
    val quantity: Double?,
    val unitPrice: Long?,
    val lineTotal: Long?,
)

data class ReceiptAdjustment(
    val label: String?,
    val amount: Long,
)

/** What the BillLocket AI service read from one photo (docs/06-ky-thuat/19, docs/06-ky-thuat/20 §2). Every field is a suggestion. */
data class ReceiptSuggestion(
    val documentKind: ReceiptDocumentKind,
    val amount: Long?,
    val amountSource: ReceiptAmountSource?,
    val needsReview: Boolean,
    val warnings: List<String>,
    val categoryId: CategoryId?,
    val noteSuggestion: String?,
    val merchant: String?,
    val date: String? = null,
    val scene: String? = null,
    val items: List<ReceiptLineItem> = emptyList(),
    val discounts: List<ReceiptAdjustment> = emptyList(),
    val surcharges: List<ReceiptAdjustment> = emptyList(),
)

enum class ReceiptFailure {
    DISABLED,
    NOT_CONFIGURED,
    UNAUTHORIZED,
    BUSY,
    NETWORK,
    CLEARTEXT_BLOCKED,
    SERVER,
    INVALID_IMAGE,
    IMAGE_TOO_LARGE,
    IMAGE_UNREADABLE,
}

sealed interface ReceiptAnalysis {
    data class Success(val suggestion: ReceiptSuggestion) : ReceiptAnalysis
    data class Failed(val failure: ReceiptFailure) : ReceiptAnalysis
}

/** Optional server-side reading of the primary photo. Off unless the user enabled and configured it. */
interface ReceiptAssistant {
    suspend fun isAvailable(): Boolean

    suspend fun analyze(imageKey: String, imageUri: String, categories: List<Category>): ReceiptAnalysis
}

sealed interface ReceiptSuggestionState {
    data object Idle : ReceiptSuggestionState
    data class Reading(val imageKey: String) : ReceiptSuggestionState
    data class Ready(
        val imageKey: String,
        val suggestion: ReceiptSuggestion,
        val amountApplied: Boolean = false,
        val amountAutoFilled: Boolean = false,
        val categoryOffered: Boolean = false,
        val categoryApplied: Boolean = false,
        val noteApplied: Boolean = false,
    ) : ReceiptSuggestionState
    data class Failed(val imageKey: String, val failure: ReceiptFailure) : ReceiptSuggestionState
    data class Dismissed(val imageKey: String) : ReceiptSuggestionState
}

val ReceiptSuggestionState.imageKey: String?
    get() = when (this) {
        ReceiptSuggestionState.Idle -> null
        is ReceiptSuggestionState.Reading -> imageKey
        is ReceiptSuggestionState.Ready -> imageKey
        is ReceiptSuggestionState.Failed -> imageKey
        is ReceiptSuggestionState.Dismissed -> imageKey
    }

/** The server's category replaces the on-device ML Kit suggestion for the same photo. */
val ReceiptSuggestionState.replacesOnDeviceCategory: Boolean
    get() = this is ReceiptSuggestionState.Ready && suggestion.categoryId != null
