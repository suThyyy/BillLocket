package com.billlocket.app.perf

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billlocket.app.feature.inbox.isPushConfigured
import com.billlocket.app.feature.inbox.realtimeEntryPoint

/**
 * mo-rong network block of PerfControlActivity (N3 syncMode, N6 searchCancelCache, throttling).
 * Scripted: `--es syncMode FULL|SWR|ETAG`, `--ez searchCancelCache false`, `--ez throttle true` (3G preset),
 * `--ez pushInsteadOfPolling false` (N5 CŨ: 30 s polling).
 */
object NetworkPerfIntents {
    const val EXTRA_SYNC_MODE = "syncMode"
    const val EXTRA_SEARCH = "searchCancelCache"
    const val EXTRA_THROTTLE = "throttle"
    const val EXTRA_PUSH = "pushInsteadOfPolling"

    fun has(intent: Intent) = intent.hasExtra(EXTRA_SYNC_MODE) || intent.hasExtra(EXTRA_SEARCH) || intent.hasExtra(EXTRA_THROTTLE) || intent.hasExtra(EXTRA_PUSH)

    /** Starts or stops the polling loop / push registration after the N5 flag (or "all") changed. */
    fun applyRealtime(context: Context) {
        runCatching { realtimeEntryPoint(context).realtimeSync().apply() }
    }

    fun apply(context: Context, intent: Intent) {
        intent.getStringExtra(EXTRA_SYNC_MODE)?.let { name ->
            PerfFlags.SyncMode.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { PerfFlags.setSyncMode(context, it) }
        }
        if (intent.hasExtra(EXTRA_SEARCH)) PerfFlags.setSearchCancelCache(context, intent.getBooleanExtra(EXTRA_SEARCH, true))
        if (intent.hasExtra(EXTRA_PUSH)) PerfFlags.setPushInsteadOfPolling(context, intent.getBooleanExtra(EXTRA_PUSH, true))
        applyRealtime(context)
        if (intent.hasExtra(EXTRA_THROTTLE)) {
            val on = intent.getBooleanExtra(EXTRA_THROTTLE, false)
            NetworkThrottle.set(context, if (on) NetworkThrottleConfig.PRESET_3G else NetworkThrottle.load(context).copy(enabled = false))
        }
    }

    fun summary(context: Context) =
        "syncMode=${PerfFlags.syncMode}(${PerfFlags.syncModeLabel}) search=${PerfFlags.searchLabel} push=${PerfFlags.pushLabel}(configured=${isPushConfigured(context)}) throttle=${NetworkThrottle.load(context)}"
}

/** [refreshKey] changes when "Tất cả CŨ/MỚI" is pressed so the controls re-read [PerfFlags]. */
@Composable
fun NetworkPerfSection(refreshKey: Int) {
    val context = LocalContext.current
    var syncMode by remember(refreshKey) { mutableStateOf(PerfFlags.syncMode) }
    var search by remember(refreshKey) { mutableStateOf(PerfFlags.searchCancelCache) }
    var push by remember(refreshKey) { mutableStateOf(PerfFlags.pushInsteadOfPolling) }
    androidx.compose.runtime.LaunchedEffect(refreshKey) { if (refreshKey > 0) NetworkPerfIntents.applyRealtime(context) }
    var throttle by remember { mutableStateOf(NetworkThrottle.load(context)) }
    var rtt by remember { mutableStateOf(throttle.rttMs.toString()) }
    var down by remember { mutableStateOf(throttle.downKbps.toString()) }
    var up by remember { mutableStateOf(throttle.upKbps.toString()) }

    fun saveThrottle(value: NetworkThrottleConfig) {
        NetworkThrottle.set(context, value)
        throttle = NetworkThrottle.config
        rtt = throttle.rttMs.toString()
        down = throttle.downKbps.toString()
        up = throttle.upKbps.toString()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mạng (mở rộng)", style = MaterialTheme.typography.titleMedium)
        Text(
            if (syncMode == PerfFlags.SyncMode.FULL) "Bạn bè: CŨ – FULL (chờ tải hết, xóa rồi ghi lại cache)"
            else "Bạn bè: MỚI – ${syncMode.name} (hiện ngay từ Room, làm mới nền${if (syncMode == PerfFlags.SyncMode.ETAG) ", If-None-Match/304" else ""})",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PerfFlags.SyncMode.entries.forEach { mode ->
                FilterChip(
                    selected = syncMode == mode,
                    onClick = {
                        syncMode = mode
                        PerfFlags.setSyncMode(context, mode)
                    },
                    label = { Text(if (mode == PerfFlags.SyncMode.FULL) "FULL (CŨ)" else mode.name) },
                )
            }
        }
        ToggleRow(
            title = if (search) "Tìm bạn: MỚI (debounce + hủy + cache)" else "Tìm bạn: CŨ (mỗi ký tự 1 request)",
            subtitle = if (search) "300 ms debounce, hủy OkHttp Call cũ, lọc RAM khi tiền tố đã complete (mở lại màn sau khi đổi)" else "Header X-Perf-Mode: legacy, không hủy, kết quả về sau ghi đè",
            checked = search,
        ) {
            search = it
            PerfFlags.setSearchCancelCache(context, it)
        }
        ToggleRow(
            title = if (push) "Thông báo: MỚI (FCM push)" else "Thông báo: CŨ (polling 30 s)",
            subtitle = when {
                !push -> "WorkManager gọi GET /notifications 30 s/lần, If-None-Match"
                isPushConfigured(context) -> "FCM data message, không polling"
                else -> "Push chưa cấu hình (thiếu app/google-services.json): sẽ không nhận được thông báo"
            },
            checked = push,
        ) {
            push = it
            PerfFlags.setPushInsteadOfPolling(context, it)
            NetworkPerfIntents.applyRealtime(context)
        }
        ToggleRow(
            title = if (throttle.enabled) "Giả lập mạng chậm: BẬT" else "Giả lập mạng chậm: TẮT",
            subtitle = "RTT ${throttle.rttMs} ms · xuống ${throttle.downKbps} kbps · lên ${throttle.upKbps} kbps",
            checked = throttle.enabled,
        ) { saveThrottle(throttle.copy(enabled = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField("RTT ms", rtt, Modifier.weight(1f)) { rtt = it }
            NumberField("Xuống kbps", down, Modifier.weight(1f)) { down = it }
            NumberField("Lên kbps", up, Modifier.weight(1f)) { up = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                saveThrottle(
                    throttle.copy(
                        rttMs = rtt.toLongOrNull() ?: throttle.rttMs,
                        downKbps = down.toLongOrNull() ?: throttle.downKbps,
                        upKbps = up.toLongOrNull() ?: throttle.upKbps,
                    ),
                )
            }) { Text("Áp dụng") }
            OutlinedButton(onClick = { saveThrottle(NetworkThrottleConfig.PRESET_3G) }) { Text("3G") }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.padding(4.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(7)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
