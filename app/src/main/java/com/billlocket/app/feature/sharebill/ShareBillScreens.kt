package com.billlocket.app.feature.sharebill

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.billlocket.app.R
import com.billlocket.app.data.local.entity.RemoteShareBillParticipantEntity
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.locale.BillLocketFormatters
import com.billlocket.app.locale.activeAppLocale
import com.billlocket.app.network.userMessageRes
import com.billlocket.app.ui.common.BillLocketEmptyState
import com.billlocket.app.ui.common.BillLocketSectionCard

@Composable
private fun money(minor: Long): String = BillLocketFormatters.formatMoney(minor, activeAppLocale())

@Composable
private fun ErrorSnackbar(error: Throwable?, host: SnackbarHostState, onShown: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(error) {
        error?.let {
            host.showSnackbar(context.getString(it.userMessageRes()))
            onShown()
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
        actions = { actions() },
    )
}

@Composable
fun CreateShareBillScreen(onBack: () -> Unit, onCreated: (String) -> Unit, viewModel: CreateShareBillViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbar(state.error, snackbar, viewModel::clearError)
    LaunchedEffect(state.createdBillId) { state.createdBillId?.let(onCreated) }
    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.share_bill_create_title), onBack) },
        bottomBar = {
            if (!state.loading && !state.notExpense) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(
                        onClick = viewModel::create,
                        enabled = state.canCreate,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.share_bill_create_action)) }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.notExpense -> Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                BillLocketEmptyState(Icons.AutoMirrored.Filled.ReceiptLong, stringResource(R.string.share_bill_only_expense), "")
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    BillLocketSectionCard {
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = viewModel::onTitle,
                            label = { Text(stringResource(R.string.share_bill_title_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.share_bill_total, money(state.totalAmountMinor)), style = MaterialTheme.typography.titleLarge)
                    }
                }
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SplitMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.mode == mode,
                                onClick = { viewModel.setMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, SplitMode.entries.size),
                            ) { Text(stringResource(if (mode == SplitMode.EQUAL) R.string.share_bill_mode_equal else R.string.share_bill_mode_custom)) }
                        }
                    }
                }
                if (state.mode == SplitMode.EQUAL) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.share_bill_include_me), Modifier.weight(1f))
                            Switch(checked = state.includeMe, onCheckedChange = viewModel::setIncludeMe)
                        }
                    }
                }
                items(state.rows, key = { "row-" + it.person.userId }) { row -> SplitRowItem(state.mode, row, viewModel) }
                if (state.mode == SplitMode.CUSTOM && state.rows.isNotEmpty()) {
                    item {
                        val remaining = state.remaining
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.share_bill_remaining, money(remaining)),
                                color = if (remaining == 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::resetSplit) { Text(stringResource(R.string.share_bill_reset_split)) }
                        }
                    }
                }
                item { Text(stringResource(R.string.share_bill_pick_friends, state.peopleCount), style = MaterialTheme.typography.titleMedium) }
                if (state.friends.isEmpty()) {
                    item { Text(stringResource(R.string.share_bill_no_friends), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(state.friends, key = { it.id }) { friend ->
                    Row(
                        Modifier.fillMaxWidth().clickable { viewModel.toggleFriend(friend.otherUserId) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = friend.otherUserId in state.selected, onCheckedChange = { viewModel.toggleFriend(friend.otherUserId) })
                        Column(Modifier.weight(1f)) {
                            Text(friend.otherDisplayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("@${friend.otherUserName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (friend.otherUserId in state.notFriendIds) {
                            Text(stringResource(R.string.share_bill_not_friend_mark), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitRowItem(mode: SplitMode, row: SplitRow, viewModel: CreateShareBillViewModel) {
    val name = if (row.person.isMe) stringResource(R.string.share_bill_me) else row.person.displayName
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (mode == SplitMode.EQUAL) {
            Text(money(row.amount), style = MaterialTheme.typography.titleSmall)
        } else {
            OutlinedTextField(
                // A cleared field must stay empty: echoing "0" back turns the next typed 20000 into 200000.
                value = if (row.locked && row.amount == 0L) "" else row.amount.toString(),
                placeholder = { Text("0") },
                onValueChange = { viewModel.onAmount(row.person.userId, it) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = if (row.locked) ({ Icon(Icons.Filled.Lock, stringResource(R.string.share_bill_unlock)) }) else null,
                modifier = Modifier.width(170.dp),
            )
            if (row.locked) TextButton(onClick = { viewModel.unlock(row.person.userId) }) { Text(stringResource(R.string.share_bill_unlock)) }
        }
    }
}

@Composable
fun ShareBillListScreen(onBack: () -> Unit, onOpen: (String) -> Unit, viewModel: ShareBillListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbar(state.error, snackbar, viewModel::clearError)
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.share_bill_list_title), onBack) {
                IconButton(onClick = viewModel::refresh, enabled = !state.refreshing) { Icon(Icons.Filled.Refresh, stringResource(R.string.friends_refresh)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.refreshing && !state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                    BillLocketEmptyState(Icons.AutoMirrored.Filled.ReceiptLong, stringResource(R.string.share_bill_empty), stringResource(R.string.share_bill_empty_hint))
                }
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.items, key = { it.bill.id }) { item -> BillCard(item, state.myUserId) { onOpen(item.bill.id) } }
                }
            }
        }
    }
}

@Composable
private fun BillCard(item: RemoteShareBillWithParticipants, myUserId: String?, onClick: () -> Unit) {
    val mine = item.participants.firstOrNull { it.userId == myUserId }
    Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.bill.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(money(item.bill.totalAmountMinor), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                stringResource(R.string.share_bill_card_sub, item.bill.createdByDisplayName, item.participants.size, statusText(item.bill.status)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            mine?.let { Text(stringResource(R.string.share_bill_my_share, money(it.shareAmountMinor), paidText(it.paidStatus)), style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun statusText(status: String): String = stringResource(
    when (status) {
        "settled" -> R.string.share_bill_status_settled
        "cancelled" -> R.string.share_bill_status_cancelled
        else -> R.string.share_bill_status_open
    },
)

@Composable
private fun paidText(status: String): String = stringResource(
    when (status) {
        "claimed_paid" -> R.string.share_bill_paid_claimed
        "confirmed" -> R.string.share_bill_paid_confirmed
        else -> R.string.share_bill_paid_unpaid
    },
)

@Composable
fun ShareBillDetailScreen(onBack: () -> Unit, viewModel: ShareBillDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbar(state.error, snackbar, viewModel::clearError)
    LaunchedEffect(state.closed) { if (state.closed) onBack() }
    var confirmCancel by remember { mutableStateOf(false) }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(stringResource(R.string.share_bill_cancel_title)) },
            text = { Text(stringResource(R.string.share_bill_cancel_message)) },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text(stringResource(R.string.action_cancel)) } },
            confirmButton = {
                Button(onClick = {
                    confirmCancel = false
                    viewModel.cancelBill()
                }) { Text(stringResource(R.string.share_bill_cancel_action)) }
            },
        )
    }
    Scaffold(
        topBar = { BackTopBar(state.bill?.bill?.title ?: stringResource(R.string.share_bill_list_title), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val bill = state.bill
        when {
            bill == null && (state.loading) -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            bill == null -> Box(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                BillLocketEmptyState(Icons.AutoMirrored.Filled.ReceiptLong, stringResource(R.string.share_bill_missing), "")
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    BillLocketSectionCard {
                        Text(money(bill.bill.totalAmountMinor), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.share_bill_card_sub, bill.bill.createdByDisplayName, bill.participants.size, statusText(bill.bill.status)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(if (bill.bill.splitMode == "custom") R.string.share_bill_mode_custom else R.string.share_bill_mode_equal),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                items(bill.participants.sortedBy { it.sortOrder }, key = { it.userId }) { p ->
                    ParticipantRow(p, state, viewModel)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
                if (state.isOwner && state.isOpen) {
                    item {
                        OutlinedButton(onClick = { confirmCancel = true }, enabled = "cancel" !in state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.share_bill_cancel_action))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantRow(p: RemoteShareBillParticipantEntity, state: ShareBillDetailState, viewModel: ShareBillDetailViewModel) {
    val isMe = p.userId == state.myUserId
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(if (isMe) stringResource(R.string.share_bill_me) else p.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${money(p.shareAmountMinor)} · ${paidText(p.paidStatus)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            !state.isOpen -> Unit
            isMe && !state.isOwner && p.paidStatus == "unpaid" ->
                Button(onClick = viewModel::claimPaid, enabled = "claim" !in state.busy) { Text(stringResource(R.string.share_bill_claim_paid)) }
            state.isOwner && !isMe && p.paidStatus != "confirmed" ->
                Button(onClick = { viewModel.confirm(p.userId) }, enabled = "confirm:${p.userId}" !in state.busy) { Text(stringResource(R.string.share_bill_confirm)) }
        }
    }
}
