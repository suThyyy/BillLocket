package com.billlocket.app.perf

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.billlocket.app.MainActivity
import com.billlocket.app.ui.theme.AppTheme

/**
 * Before/after control panel for demos (benchmark build only, launcher label "BillLocket Perf").
 *
 * Scripted use (Macrobenchmark / adb), applies the flag and finishes immediately:
 * ```
 * adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez optimized false
 * adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez paging false
 * ```
 * The flag is read on every `page()` call, so no restart is needed (except `--ez deferredStartup`,
 * read once at process start).
 */
class PerfControlActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.hasExtra(EXTRA_OPTIMIZED) || intent.hasExtra(EXTRA_FTS) || intent.hasExtra(EXTRA_AGGREGATION) || intent.hasExtra(EXTRA_PAGING) || intent.hasExtra(EXTRA_DEFERRED_STARTUP) || intent.hasExtra(EXTRA_CAPTURE)) {
            if (intent.hasExtra(EXTRA_OPTIMIZED)) PerfFlags.setOptimizedQueries(this, intent.getBooleanExtra(EXTRA_OPTIMIZED, true))
            if (intent.hasExtra(EXTRA_FTS)) PerfFlags.setFtsSearch(this, intent.getBooleanExtra(EXTRA_FTS, true))
            if (intent.hasExtra(EXTRA_AGGREGATION)) PerfFlags.setSqlAggregation(this, intent.getBooleanExtra(EXTRA_AGGREGATION, true))
            if (intent.hasExtra(EXTRA_PAGING)) PerfFlags.setPagingSearch(this, intent.getBooleanExtra(EXTRA_PAGING, true))
            if (intent.hasExtra(EXTRA_DEFERRED_STARTUP)) PerfFlags.setDeferredStartup(this, intent.getBooleanExtra(EXTRA_DEFERRED_STARTUP, true))
            if (intent.hasExtra(EXTRA_CAPTURE)) PerfFlags.setCaptureOptimized(this, intent.getBooleanExtra(EXTRA_CAPTURE, true))
            setContentView(TextView(this).apply { text = "PERF_FLAGS mode=${PerfFlags.modeLabel} paging=${PerfFlags.pagingSearch} deferredStartup=${PerfFlags.deferredStartup} capture=${PerfFlags.captureLabel}" })
            finish()
            return
        }
        setContent { AppTheme { PerfControlScreen() } }
    }

    @Composable
    private fun PerfControlScreen() {
        var optimized by remember { mutableStateOf(PerfFlags.optimizedQueries) }
        var fts by remember { mutableStateOf(PerfFlags.ftsSearch) }
        var aggregation by remember { mutableStateOf(PerfFlags.sqlAggregation) }
        var paging by remember { mutableStateOf(PerfFlags.pagingSearch) }
        var deferredStartup by remember { mutableStateOf(PerfFlags.deferredStartup) }
        var capture by remember { mutableStateOf(PerfFlags.captureOptimized) }
        var toasts by remember { mutableStateOf(PerfToasts.enabled(this)) }
        val samples by PerfStats.recent.collectAsState()

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("BillLocket – Đo hiệu năng", style = MaterialTheme.typography.headlineSmall)

                SwitchRow(
                    title = if (optimized) "Chế độ TỐI ƯU (mới)" else "Chế độ CŨ (trước tối ưu)",
                    subtitle = if (optimized) "page(): lọc + sắp xếp + LIMIT trong SQLite" else "page(): nạp toàn bộ giao dịch rồi lọc bằng Kotlin",
                    checked = optimized,
                ) {
                    optimized = it
                    PerfFlags.setOptimizedQueries(this@PerfControlActivity, it)
                }
                if (optimized) {
                    SwitchRow(
                        title = if (fts) "Tìm kiếm: FTS (chỉ mục toàn văn)" else "Tìm kiếm: LIKE '%…%'",
                        subtitle = if (fts) "Không phân biệt hoa/thường, có dấu/không dấu" else "Quét từng dòng; chỉ bỏ qua hoa/thường với chữ không dấu",
                        checked = fts,
                    ) {
                        fts = it
                        PerfFlags.setFtsSearch(this@PerfControlActivity, it)
                    }
                }
                SwitchRow(
                    title = if (aggregation) "Lịch, widget & bản đồ: SQL + lọc phát lại" else "Lịch, widget & bản đồ: cách CŨ",
                    subtitle = if (aggregation) "SUM/GROUP BY, LIMIT, cache danh mục + distinctUntilChanged (mở lại màn hình sau khi đổi)" else "Nạp toàn bộ bảng/tháng rồi lọc bằng Kotlin, không distinctUntilChanged",
                    checked = aggregation,
                ) {
                    aggregation = it
                    PerfFlags.setSqlAggregation(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (paging) "Tìm kiếm: Paging 3 (keyset)" else "Tìm kiếm: một lần 200 dòng (CŨ)",
                    subtitle = if (paging) "Tải từng trang theo con trỏ (occurred_at, id), không giới hạn kết quả" else "Một lần page() với LIMIT 200 (mở lại Tìm kiếm sau khi đổi)",
                    checked = paging,
                ) {
                    paging = it
                    PerfFlags.setPagingSearch(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (deferredStartup) "Khởi động: trì hoãn sao lưu" else "Khởi động: cách CŨ",
                    subtitle = if (deferredStartup) "Chỉ tạo AndroidPortableBackup khi có import dở (buộc dừng app sau khi đổi)" else "Tạo AndroidPortableBackup + phục hồi trong Application.onCreate",
                    checked = deferredStartup,
                ) {
                    deferredStartup = it
                    PerfFlags.setDeferredStartup(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (capture) "Chụp ảnh: MỚI (không chờ)" else "Chụp ảnh: CŨ (chờ xử lý)",
                    subtitle = if (capture) "Xử lý ảnh chạy nền, chụp tiếp ngay; vị trí lấy theo phiên và gắn bù cho ảnh trước" else "Khóa nút chụp đến khi xử lý xong; vị trí lấy riêng từng ảnh, hết 12 s thì bỏ",
                    checked = capture,
                ) {
                    capture = it
                    PerfFlags.setCaptureOptimized(this@PerfControlActivity, it)
                }
                SwitchRow("Hiện thời gian bằng toast", "Mỗi lần tải danh sách hiện \"page(): … ms\"", toasts) {
                    toasts = it
                    PerfToasts.setEnabled(this@PerfControlActivity, it)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1_000, 10_000, 50_000).forEach { count ->
                        OutlinedButton(onClick = { seed(count) }) { Text("Nạp ${count / 1000}k") }
                    }
                }
                Button(onClick = {
                    startActivity(Intent(this@PerfControlActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }, modifier = Modifier.fillMaxWidth()) { Text("Mở BillLocket") }

                Text("Lần đo gần đây", style = MaterialTheme.typography.titleMedium)
                if (samples.isEmpty()) Text("Chưa có. Mở Tìm kiếm / Home / Thống kê rồi quay lại đây.")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(samples) { s ->
                        Row(Modifier.fillMaxWidth()) {
                            Text("${s.operation} · ${s.mode}", Modifier.weight(1f))
                            Text("${s.millis} ms · ${s.rows} dòng", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.padding(4.dp))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }

    private fun seed(count: Int) {
        startActivity(
            Intent(this, PerfSeedActivity::class.java)
                .putExtra("count", count)
                .putExtra("confirmWipe", true),
        )
    }

    companion object {
        const val EXTRA_OPTIMIZED = "optimized"
        const val EXTRA_FTS = "fts"
        const val EXTRA_AGGREGATION = "aggregation"
        const val EXTRA_PAGING = "paging"
        const val EXTRA_DEFERRED_STARTUP = "deferredStartup"
        const val EXTRA_CAPTURE = "capture"
    }
}

/** Optional toast per [PerfStats] sample; off by default so it never disturbs benchmarks. */
internal object PerfToasts {
    private const val PREFS = "perf_flags"
    private const val KEY = "toasts"
    private val main = Handler(Looper.getMainLooper())

    fun enabled(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, enabled).apply()
        install(context.applicationContext, enabled)
    }

    fun install(appContext: Context, enabled: Boolean) {
        PerfStats.listener = if (!enabled) null else { s ->
            main.post {
                Toast.makeText(appContext, "${s.operation} (${s.mode}): ${s.millis} ms", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/** Runs at process start (benchmark build only) to re-install the toast hook. */
class PerfInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val ctx = context ?: return true
        PerfToasts.install(ctx.applicationContext, PerfToasts.enabled(ctx))
        return true
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
