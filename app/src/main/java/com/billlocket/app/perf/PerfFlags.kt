package com.billlocket.app.perf

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Before/after switch for docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md.
 *
 * Release builds always run the optimized paths: nothing in `main` writes `false`, and the only UI that
 * can (PerfControlActivity) exists in the debug/benchmark source sets. Keeping the legacy path lets the
 * same APK be measured and demoed in both modes on the same dataset.
 */
object PerfFlags {
    private const val PREFS = "perf_flags"
    private const val KEY_OPTIMIZED_QUERIES = "optimized_queries"
    private const val KEY_FTS_SEARCH = "fts_search"
    private const val KEY_SQL_AGGREGATION = "sql_aggregation"
    private const val KEY_PAGING_SEARCH = "paging_search"
    private const val KEY_DEFERRED_STARTUP = "deferred_startup"
    private const val KEY_CAPTURE_OPTIMIZED = "capture_optimized"
    private const val KEY_LOCATION_OPTIMIZED = "location_optimized"
    private const val KEY_SAVE_OPTIMIZED = "save_optimized"

    /** O1: `page()` filters/sorts/limits in SQL instead of loading every transaction into memory. */
    @Volatile
    var optimizedQueries: Boolean = true
        private set

    /**
     * O3: note search uses the FTS4 index (word-prefix, case/diacritic-insensitive) instead of
     * `LIKE '%..%'`. Only applies when [optimizedQueries] is on (the legacy path never uses SQL).
     */
    @Volatile
    var ftsSearch: Boolean = true
        private set

    /**
     * O3/O4: SQL aggregation for calendar, LIMIT-based widget photo/candidate queries,
     * located-only map queries with cached category names, and `distinctUntilChanged` across
     * calendar/widget/map/insights flows. Read when a flow is collected, so re-open the screen
     * after toggling.
     */
    @Volatile
    var sqlAggregation: Boolean = true
        private set

    /**
     * Nhóm 1 (N2): Search loads results with Paging 3 over a keyset PagingSource (no row cap). Off = the
     * old single `page()` call capped at `PageRequest.MAX_LIMIT` (200) rows. Read when the Search screen
     * is opened, so re-open it after toggling.
     */
    @Volatile
    var pagingSearch: Boolean = true
        private set

    /**
     * Nhóm 4: `MainApplication.onCreate` only builds `AndroidPortableBackup` (and its DB/media graph)
     * when an interrupted import needs recovery. Off = build it eagerly on every start, as before.
     * Read once in `Application.onCreate`, so force-stop the app after toggling.
     */
    @Volatile
    var deferredStartup: Boolean = true
        private set

    val deferredStartupLabel: String get() = if (deferredStartup) "MỚI" else "CŨ"

    internal fun overrideDeferredStartup(enabled: Boolean) {
        deferredStartup = enabled
    }

    /**
     * Chụp hóa đơn: không khóa nút chụp khi chuẩn hóa (xử lý nền), giải mã gần kích thước đích,
     * gắn vị trí theo phiên chụp và bổ sung cho ảnh chụp trước khi có vị trí.
     */
    @Volatile
    var captureOptimized: Boolean = true
        private set

    val captureLabel: String get() = if (captureOptimized) "MỚI" else "CŨ"

    internal fun overrideCaptureOptimized(enabled: Boolean) {
        captureOptimized = enabled
    }

    fun setCaptureOptimized(context: Context, enabled: Boolean) {
        captureOptimized = enabled
        prefs(context).edit().putBoolean(KEY_CAPTURE_OPTIMIZED, enabled).apply()
    }

    /** Vị trí khi chụp: đua nguồn vị trí, ưu tiên fix mới, gắn bù khi bật lại định vị, hỗ trợ vị trí gần đúng. */
    @Volatile
    var locationOptimized: Boolean = true
        private set

    val locationLabel: String get() = if (locationOptimized) "MỚI" else "CŨ"

    internal fun overrideLocationOptimized(enabled: Boolean) {
        locationOptimized = enabled
    }

    fun setLocationOptimized(context: Context, enabled: Boolean) {
        locationOptimized = enabled
        prefs(context).edit().putBoolean(KEY_LOCATION_OPTIMIZED, enabled).apply()
    }

    /** Bấm Lưu giao dịch: làm mới widget và kiểm tra ngân sách chạy nền, không chặn chuyển màn. */
    @Volatile
    var saveOptimized: Boolean = true
        private set

    val saveLabel: String get() = if (saveOptimized) "MỚI" else "CŨ"

    internal fun overrideSaveOptimized(enabled: Boolean) {
        saveOptimized = enabled
    }

    fun setSaveOptimized(context: Context, enabled: Boolean) {
        saveOptimized = enabled
        prefs(context).edit().putBoolean(KEY_SAVE_OPTIMIZED, enabled).apply()
    }

    fun setAll(context: Context, enabled: Boolean) {
        setOptimizedQueries(context, enabled)
        setFtsSearch(context, enabled)
        setSqlAggregation(context, enabled)
        setPagingSearch(context, enabled)
        setCaptureOptimized(context, enabled)
        setLocationOptimized(context, enabled)
        setSaveOptimized(context, enabled)
        setDeferredStartup(context, enabled)
        setAiImagePipelineOptimized(context, enabled)
        setAiPersistentCache(context, enabled)
        setQuickEntryRuleFirst(context, enabled)
        setNetworkFlags(context, enabled)
    }

    fun load(context: Context) {
        captureOptimized = prefs(context).getBoolean(KEY_CAPTURE_OPTIMIZED, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        locationOptimized = prefs(context).getBoolean(KEY_LOCATION_OPTIMIZED, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        saveOptimized = prefs(context).getBoolean(KEY_SAVE_OPTIMIZED, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        optimizedQueries = prefs(context).getBoolean(KEY_OPTIMIZED_QUERIES, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        ftsSearch = prefs(context).getBoolean(KEY_FTS_SEARCH, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        sqlAggregation = prefs(context).getBoolean(KEY_SQL_AGGREGATION, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        pagingSearch = prefs(context).getBoolean(KEY_PAGING_SEARCH, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        deferredStartup = prefs(context).getBoolean(KEY_DEFERRED_STARTUP, com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON)
        loadAiFlags(context)
        loadNetworkFlags(context)
    }

    fun setPagingSearch(context: Context, enabled: Boolean) {
        pagingSearch = enabled
        prefs(context).edit().putBoolean(KEY_PAGING_SEARCH, enabled).apply()
    }

    fun setDeferredStartup(context: Context, enabled: Boolean) {
        deferredStartup = enabled
        prefs(context).edit().putBoolean(KEY_DEFERRED_STARTUP, enabled).commit()
    }

    fun setSqlAggregation(context: Context, enabled: Boolean) {
        sqlAggregation = enabled
        prefs(context).edit().putBoolean(KEY_SQL_AGGREGATION, enabled).apply()
    }

    fun setFtsSearch(context: Context, enabled: Boolean) {
        ftsSearch = enabled
        prefs(context).edit().putBoolean(KEY_FTS_SEARCH, enabled).apply()
    }

    /** Short label of the active mode, recorded with each [PerfStats] sample. */
    val modeLabel: String
        get() = when {
            !optimizedQueries -> "CŨ"
            ftsSearch -> "SQL+FTS"
            else -> "SQL"
        }

    fun setOptimizedQueries(context: Context, enabled: Boolean) {
        optimizedQueries = enabled
        prefs(context).edit().putBoolean(KEY_OPTIMIZED_QUERIES, enabled).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // --- mo-rong: ai ---
    private const val KEY_AI_IMAGE_PIPELINE = "ai_image_pipeline_optimized"
    private const val KEY_AI_IMAGE_USE_WEBP = "ai_image_use_webp"
    private const val KEY_AI_IMAGE_QUALITY = "ai_image_quality"
    private const val KEY_AI_PERSISTENT_CACHE = "ai_persistent_cache"
    private const val KEY_QUICK_ENTRY_RULE_FIRST = "quick_entry_rule_first"

    const val DEFAULT_AI_IMAGE_QUALITY = 85

    @Volatile
    var aiImagePipelineOptimized: Boolean = true
        private set

    val aiImagePipelineLabel: String get() = if (aiImagePipelineOptimized) "MỚI" else "CŨ"

    internal fun overrideAiImagePipelineOptimized(enabled: Boolean) {
        aiImagePipelineOptimized = enabled
    }

    fun setAiImagePipelineOptimized(context: Context, enabled: Boolean) {
        aiImagePipelineOptimized = enabled
        prefs(context).edit().putBoolean(KEY_AI_IMAGE_PIPELINE, enabled).apply()
    }

    @Volatile
    var aiImageUseWebp: Boolean = false
        private set

    val aiImageFormatLabel: String get() = if (aiImageUseWebp) "WebP" else "JPEG"

    internal fun overrideAiImageUseWebp(enabled: Boolean) {
        aiImageUseWebp = enabled
    }

    fun setAiImageUseWebp(context: Context, enabled: Boolean) {
        aiImageUseWebp = enabled
        prefs(context).edit().putBoolean(KEY_AI_IMAGE_USE_WEBP, enabled).apply()
    }

    @Volatile
    var aiImageQuality: Int = DEFAULT_AI_IMAGE_QUALITY
        private set

    internal fun overrideAiImageQuality(quality: Int) {
        aiImageQuality = quality.coerceIn(50, 100)
    }

    fun setAiImageQuality(context: Context, quality: Int) {
        val clamped = quality.coerceIn(50, 100)
        aiImageQuality = clamped
        prefs(context).edit().putInt(KEY_AI_IMAGE_QUALITY, clamped).apply()
    }

    @Volatile
    var aiPersistentCache: Boolean = true
        private set

    val aiPersistentCacheLabel: String get() = if (aiPersistentCache) "MỚI" else "CŨ"

    internal fun overrideAiPersistentCache(enabled: Boolean) {
        aiPersistentCache = enabled
    }

    fun setAiPersistentCache(context: Context, enabled: Boolean) {
        aiPersistentCache = enabled
        prefs(context).edit().putBoolean(KEY_AI_PERSISTENT_CACHE, enabled).apply()
    }

    @Volatile
    var quickEntryRuleFirst: Boolean = true
        private set

    val quickEntryRuleFirstLabel: String get() = if (quickEntryRuleFirst) "MỚI" else "CŨ"

    internal fun overrideQuickEntryRuleFirst(enabled: Boolean) {
        quickEntryRuleFirst = enabled
    }

    fun setQuickEntryRuleFirst(context: Context, enabled: Boolean) {
        quickEntryRuleFirst = enabled
        prefs(context).edit().putBoolean(KEY_QUICK_ENTRY_RULE_FIRST, enabled).apply()
    }

    private fun loadAiFlags(context: Context) {
        val p = prefs(context)
        val def = com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON
        aiImagePipelineOptimized = p.getBoolean(KEY_AI_IMAGE_PIPELINE, def)
        aiImageUseWebp = p.getBoolean(KEY_AI_IMAGE_USE_WEBP, false)
        aiImageQuality = p.getInt(KEY_AI_IMAGE_QUALITY, DEFAULT_AI_IMAGE_QUALITY).coerceIn(50, 100)
        aiPersistentCache = p.getBoolean(KEY_AI_PERSISTENT_CACHE, def)
        quickEntryRuleFirst = p.getBoolean(KEY_QUICK_ENTRY_RULE_FIRST, def)
    }

    // --- mo-rong: network ---

    enum class SyncMode { FULL, SWR, ETAG }

    /**
     * N3, Friends list: FULL (CŨ) = spinner, download everything, rewrite the cache, then show;
     * SWR = show Room at once and refresh in background; ETAG = SWR + `If-None-Match`, a 304 skips parse and DB write.
     * Read when the Friends screen opens.
     */
    @Volatile
    var syncMode: SyncMode = SyncMode.ETAG
        private set

    val syncModeLabel: String get() = syncModeLabel(syncMode)

    fun syncModeLabel(mode: SyncMode): String = if (mode == SyncMode.FULL) "CŨ" else "MỚI/${mode.name}"

    fun setSyncMode(context: Context, mode: SyncMode) {
        syncMode = mode
        prefs(context).edit().putString(KEY_SYNC_MODE, mode.name).apply()
    }

    /**
     * N6, Find friends: on = 300 ms debounce + cancel the in-flight OkHttp Call + client prefix cache when the
     * previous prefix was `complete`; off (CŨ) = one request per keystroke with `X-Perf-Mode: legacy`, last arrival wins.
     */
    @Volatile
    var searchCancelCache: Boolean = true
        private set

    val searchLabel: String get() = if (searchCancelCache) "MỚI" else "CŨ"

    fun setSearchCancelCache(context: Context, enabled: Boolean) {
        searchCancelCache = enabled
        prefs(context).edit().putBoolean(KEY_SEARCH_CANCEL_CACHE, enabled).apply()
    }

    /**
     * N5: on = FCM data messages (no polling); off (CŨ) = poll GET /notifications every 30 s with WorkManager.
     * Without google-services.json push is "not configured" and nothing arrives; PerfControlActivity says so.
     */
    @Volatile
    var pushInsteadOfPolling: Boolean = true
        private set

    val pushLabel: String get() = if (pushInsteadOfPolling) "MỚI" else "CŨ"

    fun setPushInsteadOfPolling(context: Context, enabled: Boolean) {
        pushInsteadOfPolling = enabled
        prefs(context).edit().putBoolean(KEY_PUSH_INSTEAD_OF_POLLING, enabled).apply()
    }

    internal fun overrideNetworkFlags(syncMode: SyncMode, searchCancelCache: Boolean, pushInsteadOfPolling: Boolean = true) {
        this.syncMode = syncMode
        this.searchCancelCache = searchCancelCache
        this.pushInsteadOfPolling = pushInsteadOfPolling
    }

    private fun setNetworkFlags(context: Context, enabled: Boolean) {
        setSyncMode(context, if (enabled) SyncMode.ETAG else SyncMode.FULL)
        setSearchCancelCache(context, enabled)
        setPushInsteadOfPolling(context, enabled)
    }

    private fun loadNetworkFlags(context: Context) {
        val defaultsOn = com.billlocket.app.BuildConfig.PERF_DEFAULTS_ON
        syncMode = prefs(context).getString(KEY_SYNC_MODE, null)
            ?.let { name -> SyncMode.entries.firstOrNull { it.name == name } }
            ?: if (defaultsOn) SyncMode.ETAG else SyncMode.FULL
        searchCancelCache = prefs(context).getBoolean(KEY_SEARCH_CANCEL_CACHE, defaultsOn)
        pushInsteadOfPolling = prefs(context).getBoolean(KEY_PUSH_INSTEAD_OF_POLLING, defaultsOn)
    }

    private const val KEY_SYNC_MODE = "net_sync_mode"
    private const val KEY_SEARCH_CANCEL_CACHE = "net_search_cancel_cache"
    private const val KEY_PUSH_INSTEAD_OF_POLLING = "net_push_instead_of_polling"
}

/** Last measured durations, shown by PerfControlActivity / toasts during demos. In-memory only. */
object PerfStats {
    data class Sample(val operation: String, val mode: String, val millis: Long, val rows: Int)

    private val _recent = MutableStateFlow<List<Sample>>(emptyList())
    val recent: StateFlow<List<Sample>> = _recent

    /** Optional hook (set by the perf control screen) to surface each sample, e.g. as a toast. */
    @Volatile
    var listener: ((Sample) -> Unit)? = null

    fun record(operation: String, mode: String, millis: Long, rows: Int) {
        val sample = Sample(operation, mode, millis, rows)
        _recent.update { (listOf(sample) + it).take(MAX) }
        runCatching { android.util.Log.i("PerfStats", "$operation mode=$mode ms=$millis rows=$rows") }
        listener?.invoke(sample)
    }

    private const val MAX = 20
}
