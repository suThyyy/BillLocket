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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        if (intent.hasExtra(EXTRA_OPTIMIZED) || intent.hasExtra(EXTRA_FTS) || intent.hasExtra(EXTRA_AGGREGATION) || intent.hasExtra(EXTRA_PAGING) || intent.hasExtra(EXTRA_DEFERRED_STARTUP) || intent.hasExtra(EXTRA_CAPTURE) || intent.hasExtra(EXTRA_LOCATION) || intent.hasExtra(EXTRA_SAVE) || intent.hasExtra(EXTRA_AI_IMAGE) || intent.hasExtra(EXTRA_AI_WEBP) || intent.hasExtra(EXTRA_AI_QUALITY) || intent.hasExtra(EXTRA_AI_CACHE) || intent.hasExtra(EXTRA_QUICK_ENTRY_RULE) || intent.hasExtra(EXTRA_ALL) || NetworkPerfIntents.has(intent)) {
            if (intent.hasExtra(EXTRA_ALL)) PerfFlags.setAll(this, intent.getBooleanExtra(EXTRA_ALL, true))
            if (intent.hasExtra(EXTRA_OPTIMIZED)) PerfFlags.setOptimizedQueries(this, intent.getBooleanExtra(EXTRA_OPTIMIZED, true))
            if (intent.hasExtra(EXTRA_FTS)) PerfFlags.setFtsSearch(this, intent.getBooleanExtra(EXTRA_FTS, true))
            if (intent.hasExtra(EXTRA_AGGREGATION)) PerfFlags.setSqlAggregation(this, intent.getBooleanExtra(EXTRA_AGGREGATION, true))
            if (intent.hasExtra(EXTRA_PAGING)) PerfFlags.setPagingSearch(this, intent.getBooleanExtra(EXTRA_PAGING, true))
            if (intent.hasExtra(EXTRA_DEFERRED_STARTUP)) PerfFlags.setDeferredStartup(this, intent.getBooleanExtra(EXTRA_DEFERRED_STARTUP, true))
            if (intent.hasExtra(EXTRA_CAPTURE)) PerfFlags.setCaptureOptimized(this, intent.getBooleanExtra(EXTRA_CAPTURE, true))
            if (intent.hasExtra(EXTRA_LOCATION)) PerfFlags.setLocationOptimized(this, intent.getBooleanExtra(EXTRA_LOCATION, true))
            if (intent.hasExtra(EXTRA_SAVE)) PerfFlags.setSaveOptimized(this, intent.getBooleanExtra(EXTRA_SAVE, true))
            if (intent.hasExtra(EXTRA_AI_IMAGE)) PerfFlags.setAiImagePipelineOptimized(this, intent.getBooleanExtra(EXTRA_AI_IMAGE, true))
            if (intent.hasExtra(EXTRA_AI_WEBP)) PerfFlags.setAiImageUseWebp(this, intent.getBooleanExtra(EXTRA_AI_WEBP, false))
            if (intent.hasExtra(EXTRA_AI_QUALITY)) PerfFlags.setAiImageQuality(this, intent.getIntExtra(EXTRA_AI_QUALITY, PerfFlags.DEFAULT_AI_IMAGE_QUALITY))
            if (intent.hasExtra(EXTRA_AI_CACHE)) PerfFlags.setAiPersistentCache(this, intent.getBooleanExtra(EXTRA_AI_CACHE, true))
            if (intent.hasExtra(EXTRA_QUICK_ENTRY_RULE)) PerfFlags.setQuickEntryRuleFirst(this, intent.getBooleanExtra(EXTRA_QUICK_ENTRY_RULE, true))
            NetworkPerfIntents.apply(this, intent)
            setContentView(TextView(this).apply { text = "PERF_FLAGS mode=${PerfFlags.modeLabel} paging=${PerfFlags.pagingSearch} deferredStartup=${PerfFlags.deferredStartup} capture=${PerfFlags.captureLabel} location=${PerfFlags.locationLabel} save=${PerfFlags.saveLabel} aiImage=${PerfFlags.aiImagePipelineLabel}(${PerfFlags.aiImageFormatLabel}q${PerfFlags.aiImageQuality}) aiCache=${PerfFlags.aiPersistentCacheLabel} quickEntry=${PerfFlags.quickEntryRuleFirstLabel} ${NetworkPerfIntents.summary(this@PerfControlActivity)}" })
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
        var location by remember { mutableStateOf(PerfFlags.locationOptimized) }
        var save by remember { mutableStateOf(PerfFlags.saveOptimized) }
        var aiImage by remember { mutableStateOf(PerfFlags.aiImagePipelineOptimized) }
        var aiWebp by remember { mutableStateOf(PerfFlags.aiImageUseWebp) }
        var aiCache by remember { mutableStateOf(PerfFlags.aiPersistentCache) }
        var quickEntryRule by remember { mutableStateOf(PerfFlags.quickEntryRuleFirst) }
        var toasts by remember { mutableStateOf(PerfToasts.enabled(this)) }
        var networkKey by remember { mutableStateOf(0) }
        val samples by PerfStats.recent.collectAsState()

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("BillLocket – Đo hiệu năng", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Tất cả CŨ", true to "Tất cả MỚI").forEach { (on, label) ->
                        OutlinedButton(onClick = {
                            PerfFlags.setAll(this@PerfControlActivity, on)
                            optimized = on; fts = on; aggregation = on; paging = on
                            deferredStartup = on; capture = on; location = on; save = on
                            aiImage = on; aiCache = on; quickEntryRule = on
                            networkKey++
                        }) { Text(label) }
                    }
                }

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
                    title = if (deferredStartup) "Khởi động: MỚI" else "Khởi động: CŨ",
                    subtitle = if (deferredStartup) "Bỏ 60 lệnh SQL lặp khi mở DB, lên lịch WorkManager sau khung hình đầu, trì hoãn sao lưu (buộc dừng app sau khi đổi)" else "Chạy lại 60 lệnh SQL mỗi lần mở DB, WorkManager + sao lưu trên luồng chính",
                    checked = deferredStartup,
                ) {
                    deferredStartup = it
                    PerfFlags.setDeferredStartup(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (capture) "Chụp ảnh: MỚI (không chờ)" else "Chụp ảnh: CŨ (chờ xử lý)",
                    subtitle = if (capture) "Xử lý ảnh chạy nền, chụp tiếp ngay (mở lại màn chụp sau khi đổi)" else "Khóa nút chụp đến khi xử lý xong từng ảnh",
                    checked = capture,
                ) {
                    capture = it
                    PerfFlags.setCaptureOptimized(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (location) "Vị trí khi chụp: MỚI" else "Vị trí khi chụp: CŨ",
                    subtitle = if (location) "Nguồn nào có trước dùng trước, ưu tiên vị trí mới, gắn bù khi bật lại định vị (mở lại màn chụp)" else "Chờ đủ mọi nguồn 12 s, dùng lại vị trí cũ tới 10 phút, lỗi thì bỏ",
                    checked = location,
                ) {
                    location = it
                    PerfFlags.setLocationOptimized(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = if (save) "Bấm Lưu: MỚI (không chờ widget)" else "Bấm Lưu: CŨ (chờ widget)",
                    subtitle = if (save) "Làm mới widget và ngân sách chạy nền sau khi chuyển màn" else "Làm mới lần lượt 4 widget xong mới chuyển màn",
                    checked = save,
                ) {
                    save = it
                    PerfFlags.setSaveOptimized(this@PerfControlActivity, it)
                }
                // --- mo-rong: ai ---
                SwitchRow(
                    title = "N1 Pipeline ảnh AI: ${if (aiImage) "MỚI" else "CŨ"}",
                    subtitle = if (aiImage) "ImageDecoder ≤1600px, mở 1 lần, bỏ ML Kit song song khi AI server bật" else "BitmapFactory ≤2048px q90, mở 3 lần, chạy song song ML Kit",
                    checked = aiImage,
                ) {
                    aiImage = it
                    PerfFlags.setAiImagePipelineOptimized(this@PerfControlActivity, it)
                }
                if (aiImage) {
                    SwitchRow(
                        title = "N1 Định dạng upload: ${if (aiWebp) "WebP" else "JPEG"} (q${PerfFlags.aiImageQuality})",
                        subtitle = if (aiWebp) "Thử nghiệm WebP lossy không EXIF" else "Mặc định JPEG không EXIF",
                        checked = aiWebp,
                    ) {
                        aiWebp = it
                        PerfFlags.setAiImageUseWebp(this@PerfControlActivity, it)
                    }
                }
                SwitchRow(
                    title = "N2 Cache AI bền: ${if (aiCache) "MỚI" else "CŨ"}",
                    subtitle = if (aiCache) "Cache SHA-256 trên đĩa (cacheDir/ai-cache) qua khởi động lại" else "Chỉ cache RAM trong phiên chạy",
                    checked = aiCache,
                ) {
                    aiCache = it
                    PerfFlags.setAiPersistentCache(this@PerfControlActivity, it)
                }
                SwitchRow(
                    title = "N2 Nhập nhanh quy tắc trước: ${if (quickEntryRule) "MỚI" else "CŨ"}",
                    subtitle = if (quickEntryRule) "Tách tiền/ngày/danh mục cục bộ trước, chỉ gọi server khi không chắc" else "Luôn gọi AI server khi đã bật",
                    checked = quickEntryRule,
                ) {
                    quickEntryRule = it
                    PerfFlags.setQuickEntryRuleFirst(this@PerfControlActivity, it)
                }
                NetworkPerfSection(networkKey)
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    samples.forEach { s ->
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
        const val EXTRA_LOCATION = "location"
        const val EXTRA_SAVE = "save"
        const val EXTRA_AI_IMAGE = "aiImage"
        const val EXTRA_AI_WEBP = "aiWebp"
        const val EXTRA_AI_QUALITY = "aiQuality"
        const val EXTRA_AI_CACHE = "aiCache"
        const val EXTRA_QUICK_ENTRY_RULE = "quickEntryRule"
        const val EXTRA_ALL = "all"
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
