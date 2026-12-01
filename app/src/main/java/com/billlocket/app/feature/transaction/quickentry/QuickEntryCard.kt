package com.billlocket.app.feature.transaction.quickentry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billlocket.app.R
import com.billlocket.app.feature.transaction.ai.ReceiptFailure

private val LocketYellow = Color(0xFFFFD600)
private val LocketDarkCard = Color(0xFF1C1C1E)
private val LocketBorder = Color(0x33FFD600)
private val LocketMuted = Color(0xFF9E9E9E)
private val LocketWarning = Color(0xFFFFB74D)

/** Tells the user which fields a sentence filled, with undo (docs/06-ky-thuat/20 §3.5). */
@Composable
fun QuickEntryCard(
    state: QuickEntryState,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state !is QuickEntryState.Idle,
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
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val applied = state as? QuickEntryState.Applied
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state is QuickEntryState.Parsing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LocketYellow)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LocketYellow, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = when {
                            state is QuickEntryState.Parsing -> stringResource(R.string.quick_entry_parsing)
                            applied != null && applied.filled.isEmpty() -> stringResource(R.string.quick_entry_nothing)
                            applied != null -> stringResource(R.string.quick_entry_filled, filledLabels(applied.filled))
                            else -> ""
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    )
                    if (applied != null) {
                        if (applied.canUndo) {
                            TextButton(onClick = onUndo, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Text(stringResource(R.string.quick_entry_undo), color = LocketYellow, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.quick_entry_dismiss_cd), tint = LocketMuted)
                        }
                    }
                }
                if (applied?.amountMismatch == true) {
                    Text(stringResource(R.string.quick_entry_amount_mismatch), color = LocketWarning, style = MaterialTheme.typography.bodySmall)
                }
                applied?.failure?.let { failure ->
                    Text(
                        stringResource(
                            when (failure) {
                                ReceiptFailure.UNAUTHORIZED -> R.string.receipt_ai_error_unauthorized
                                ReceiptFailure.CLEARTEXT_BLOCKED -> R.string.receipt_ai_error_cleartext
                                else -> R.string.quick_entry_offline
                            }
                        ),
                        color = LocketWarning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (applied != null) {
                    Text(
                        text = stringResource(if (applied.usedServer) R.string.receipt_ai_footer else R.string.quick_entry_footer_device),
                        color = LocketMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun filledLabels(filled: Set<QuickEntryField>): String {
    val labels = QuickEntryField.entries.filter { it in filled }.map { field ->
        stringResource(
            when (field) {
                QuickEntryField.TYPE -> R.string.quick_entry_field_type
                QuickEntryField.AMOUNT -> R.string.quick_entry_field_amount
                QuickEntryField.CATEGORY -> R.string.quick_entry_field_category
                QuickEntryField.ACCOUNT -> R.string.quick_entry_field_account
                QuickEntryField.DATE -> R.string.quick_entry_field_date
                QuickEntryField.NOTE -> R.string.quick_entry_field_note
            }
        )
    }
    return labels.joinToString(", ")
}
