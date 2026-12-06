package com.billlocket.app.feature.inbox

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.R
import com.billlocket.app.data.local.entity.RemoteNotificationEntity
import com.billlocket.app.network.userMessageRes
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import com.billlocket.app.ui.common.BillLocketEmptyState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxState(
    val items: List<RemoteNotificationEntity> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: Throwable? = null,
)

@HiltViewModel
class InboxViewModel @Inject constructor(private val repository: InboxRepository) : ViewModel() {
    private val mode = PerfFlags.syncMode
    private val _state = MutableStateFlow(InboxState())
    val state: StateFlow<InboxState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            var refreshed = false
            launch {
                if (mode == PerfFlags.SyncMode.FULL) _state.update { it.copy(loading = true) }
                sync()
                refreshed = true
                _state.update { it.copy(loading = false) }
            }
            // Server orders by updatedAt; the screen shows createdAt DESC from Room (HOP-DONG-API §4.1.7).
            repository.observe().collect { list ->
                val show = mode != PerfFlags.SyncMode.FULL || refreshed
                _state.update { it.copy(items = list, loading = !show || (list.isEmpty() && !refreshed)) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { sync() }
    }

    fun open(item: RemoteNotificationEntity) {
        if (item.readAt != null) return
        viewModelScope.launch {
            try {
                repository.markRead(item.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e) }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private suspend fun sync() {
        _state.update { it.copy(refreshing = true) }
        val started = SystemClock.elapsedRealtime()
        try {
            val result = repository.refresh(mode)
            PerfStats.record(
                "thông báo: tải [${if (result.report.notModified) "304" else "200"}] ${result.report.bodyBytes} B",
                PerfFlags.syncModeLabel(mode),
                SystemClock.elapsedRealtime() - started,
                result.report.bodyBytes.toInt(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e) }
        } finally {
            _state.update { it.copy(refreshing = false) }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun InboxScreen(
    onBack: () -> Unit,
    onOpenShareBill: (String) -> Unit,
    onOpenFriends: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(context.getString(it.userMessageRes()))
            viewModel.clearError()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.inbox_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
                actions = { IconButton(onClick = viewModel::refresh, enabled = !state.refreshing) { Icon(Icons.Filled.Refresh, stringResource(R.string.friends_refresh)) } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.refreshing && !state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                    BillLocketEmptyState(Icons.Filled.Notifications, stringResource(R.string.inbox_empty), "")
                }
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.items, key = { it.id }) { item ->
                        val unread = item.readAt == null
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = if (unread) 3.dp else 0.dp,
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.open(item)
                                if (NotificationTypes.isBill(item.type)) onOpenShareBill(item.entityId) else onOpenFriends()
                            },
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.title, fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal)
                                if (item.body.isNotBlank()) Text(item.body, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.createdAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
