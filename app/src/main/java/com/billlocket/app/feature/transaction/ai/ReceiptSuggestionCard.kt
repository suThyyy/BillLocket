package com.billlocket.app.feature.transaction.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billlocket.app.R
import com.billlocket.app.domain.model.Category
import com.billlocket.app.locale.BillLocketFormatters
import com.billlocket.app.locale.activeAppLocale

private val LocketYellow = Color(0xFFFFD600)
private val LocketDarkCard = Color(0xFF1C1C1E)
private val LocketBorder = Color(0x33FFD600)
private val LocketMuted = Color(0xFF9E9E9E)
private val LocketWarning = Color(0xFFFFB74D)

/** Suggestions read by the BillLocket AI service from the primary photo (docs/06-ky-thuat/20 §2.4). */
@Composable
fun ReceiptSuggestionCard(
    state: ReceiptSuggestionState,
    categories: List<Category>,
    onApplyAmount: () -> Unit,
    onApplyCategory: () -> Unit,
    onApplyNote: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = state as? ReceiptSuggestionState.Ready
    val category = ready?.takeIf { it.categoryOffered }?.suggestion?.categoryId?.let { id -> categories.firstOrNull { it.id == id } }
    val note = ready?.suggestion?.noteSuggestion?.takeUnless { ready.noteApplied }
    val amount = ready?.suggestion?.amount
    val failureMessage = (state as? ReceiptSuggestionState.Failed)?.failure?.let { failure ->
        when (failure) {
            ReceiptFailure.UNAUTHORIZED -> R.string.receipt_ai_error_unauthorized
            ReceiptFailure.CLEARTEXT_BLOCKED -> R.string.receipt_ai_error_cleartext
            // Network, busy and server problems stay silent: the user simply enters the amount.
            else -> null
        }
    }
    val visible = state is ReceiptSuggestionState.Reading ||
        failureMessage != null ||
        (ready != null && (amount != null || category != null || note != null))

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = LocketDarkCard,
            border = BorderStroke(1.dp, LocketBorder),
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Header(showDismiss = ready != null, onDismiss = onDismiss)
                when {
                    state is ReceiptSuggestionState.Reading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LocketYellow)
                        Text(stringResource(R.string.receipt_ai_reading), color = LocketMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    failureMessage != null -> Text(
                        stringResource(failureMessage),
                        color = LocketWarning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    ready != null -> {
                        if (amount != null) {
                            SuggestionRow(
                                label = stringResource(R.string.receipt_ai_amount_label),
                                value = BillLocketFormatters.formatMoney(amount, activeAppLocale()),
                                done = ready.amountApplied,
                                doneLabel = stringResource(R.string.receipt_ai_amount_filled),
                                actionLabel = stringResource(R.string.ai_apply),
                                onAction = onApplyAmount,
                            )
                            if (ready.suggestion.needsReview) {
                                Text(
                                    text = stringResource(reviewMessage(ready.suggestion.warnings)),
                                    color = LocketWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        if (category != null) {
                            SuggestionRow(
                                label = stringResource(R.string.receipt_ai_category_label),
                                value = category.name,
                                done = false,
                                doneLabel = "",
                                actionLabel = stringResource(R.string.ai_apply),
                                onAction = onApplyCategory,
                            )
                        }
                        if (note != null) {
                            SuggestionRow(
                                label = stringResource(R.string.receipt_ai_note_label),
                                value = note,
                                done = false,
                                doneLabel = "",
                                actionLabel = stringResource(R.string.receipt_ai_add_note),
                                onAction = onApplyNote,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.receipt_ai_footer),
                    color = LocketMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

private fun reviewMessage(warnings: List<String>): Int = when {
    "TOTAL_NOT_VISIBLE" in warnings -> R.string.receipt_ai_check_total_not_visible
    "TOTAL_MISMATCH" in warnings -> R.string.receipt_ai_check_total_mismatch
    else -> R.string.receipt_ai_check_generic
}

@Composable
private fun Header(showDismiss: Boolean, onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(LocketYellow.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LocketYellow, modifier = Modifier.size(16.dp))
        }
        Text(
            text = stringResource(R.string.receipt_ai_title),
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (showDismiss) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.receipt_ai_dismiss_cd), tint = LocketMuted)
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    label: String,
    value: String,
    done: Boolean,
    doneLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, color = LocketMuted, style = MaterialTheme.typography.labelSmall)
            Text(
                value,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (done) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = LocketYellow, modifier = Modifier.size(16.dp))
                Text(doneLabel, color = LocketYellow, style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = LocketYellow, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 40.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
