/**
 * Copyright (c) 2025 lcaohoanq. All rights reserved.
 * This software is the confidential and proprietary information of lcaohoanq.
 * You shall not disclose such confidential information and shall use it only in
 * accordance with the terms of the license agreement you entered into with lcaohoanq.
 */
package com.billlocket.app

import android.app.Application
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import androidx.tracing.Trace
import androidx.work.Configuration
import com.billlocket.app.backup.AndroidPortableBackup
import com.billlocket.app.di.ApplicationScope
import com.billlocket.app.feature.inbox.RealtimeSync
import com.billlocket.app.media.MediaWorkScheduler
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfTrace
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okio.Path.Companion.toPath

@HiltAndroidApp
class MainApplication : Application(), Configuration.Provider {

    @Inject lateinit var portableBackup: Lazy<AndroidPortableBackup>
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope
    @Inject lateinit var realtimeSync: Lazy<RealtimeSync>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        Trace.beginSection(PerfTrace.APP_ON_CREATE)
        try { onCreateTraced() } finally { Trace.endSection() }
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun onCreateTraced() {
        super.onCreate()
        PerfFlags.load(this)

        // Recovery must finish before any screen reads media/images, so it stays synchronous;
        // only the common no-recovery start skips constructing the backup graph.
        if (!PerfFlags.deferredStartup || AndroidPortableBackup.hasInterruptedImport(this)) portableBackup.get()

        // Method 1: Using setSafe (recommended)
        SingletonImageLoader.setSafe {
            ImageLoader.Builder(this@MainApplication)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(this@MainApplication, 0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(this@MainApplication.cacheDir.resolve("image_cache").absolutePath.toPath())
                        .maxSizeBytes(512L * 1024 * 1024) // 512MB
                        .build()
                }
                .crossfade(true)
                .build()
        }

        // N5: start polling or register for push once the session is known; off the main thread.
        appScope.launch { realtimeSync.get().start(appScope) }

        MediaWorkScheduler.scheduleOnStartup(
            context = this,
            deferred = PerfFlags.deferredStartup,
            appScope = appScope,
        )
    }
}
