package com.billlocket.app.media

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.domain.port.MediaStorePort
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.perf.PerfStats
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MediaReconciliationWorker(appContext: Context, parameters: WorkerParameters) :
    CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result {
        val dependencies = EntryPointAccessors.fromApplication(applicationContext, MediaWorkerEntryPoint::class.java)
        return when (dependencies.mediaStore().reconcile(dependencies.clock().nowEpochMillis())) {
            is Outcome.Success -> Result.success()
            is Outcome.Failure -> Result.retry()
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MediaWorkerEntryPoint {
    fun mediaStore(): MediaStorePort
    fun clock(): Clock
}

object MediaWorkScheduler {
    private const val UNIQUE_WORK = "billlocket-media-reconciliation"
    private const val DEFERRED_FALLBACK_DELAY_MS = 2_000L

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<MediaReconciliationWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(UNIQUE_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun scheduleOnStartup(
        context: Context,
        deferred: Boolean,
        appScope: CoroutineScope,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) {
        val appContext = context.applicationContext
        if (!deferred) {
            runMeasured(deferred = false, onMainThread = isMainThread()) { schedule(appContext) }
            return
        }
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull()
        val app = appContext as? Application
        if (mainLooper != null && app != null) {
            val handler = Handler(mainLooper)
            var callbacks: Application.ActivityLifecycleCallbacks? = null
            var fallback: Runnable? = null
            scheduleAfterFirstFrame(
                registerOnFirstFrame = { trigger ->
                    val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
                        override fun onActivityResumed(activity: Activity) {
                            // Queue after the first resumed frame pass finishes drawing so startup work never precedes TTID.
                            runCatching {
                                Choreographer.getInstance().postFrameCallback {
                                    handler.post { trigger() }
                                }
                            }.onFailure { handler.post { trigger() } }
                        }
                        override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
                        override fun onActivityStarted(a: Activity) = Unit
                        override fun onActivityPaused(a: Activity) = Unit
                        override fun onActivityStopped(a: Activity) = Unit
                        override fun onActivitySaveInstanceState(a: Activity, out: Bundle) = Unit
                        override fun onActivityDestroyed(a: Activity) = Unit
                    }
                    callbacks = lifecycleCallbacks
                    app.registerActivityLifecycleCallbacks(lifecycleCallbacks)
                },
                unregister = {
                    callbacks?.let(app::unregisterActivityLifecycleCallbacks)
                    callbacks = null
                    fallback?.let(handler::removeCallbacks)
                    fallback = null
                },
                scheduleFallback = { trigger ->
                    val runnable = Runnable { trigger() }
                    fallback = runnable
                    handler.postDelayed(runnable, DEFERRED_FALLBACK_DELAY_MS)
                },
                runBackground = {
                    appScope.launch(ioDispatcher) {
                        runMeasured(deferred = true, onMainThread = isMainThread()) { schedule(appContext) }
                    }
                },
            )
        } else {
            appScope.launch(ioDispatcher) {
                runMeasured(deferred = true, onMainThread = false) { schedule(appContext) }
            }
        }
    }

    internal fun scheduleAfterFirstFrame(
        registerOnFirstFrame: (trigger: () -> Unit) -> Unit,
        unregister: () -> Unit,
        scheduleFallback: (trigger: () -> Unit) -> Unit,
        runBackground: () -> Unit,
    ) {
        val dispatched = AtomicBoolean(false)
        val triggerOnce = {
            if (dispatched.compareAndSet(false, true)) {
                unregister()
                runBackground()
            }
        }
        registerOnFirstFrame(triggerOnce)
        scheduleFallback(triggerOnce)
    }

    internal fun scheduleWithRunner(
        deferred: Boolean,
        appScope: CoroutineScope,
        ioDispatcher: CoroutineDispatcher,
        isMainThread: () -> Boolean,
        enqueue: () -> Unit,
    ) {
        if (!deferred) {
            runMeasured(deferred = false, onMainThread = isMainThread(), enqueue = enqueue)
            return
        }
        appScope.launch(ioDispatcher) {
            runMeasured(deferred = true, onMainThread = isMainThread(), enqueue = enqueue)
        }
    }

    private inline fun runMeasured(deferred: Boolean, onMainThread: Boolean, enqueue: () -> Unit) {
        val started = System.nanoTime()
        enqueue()
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        val flagLabel = if (deferred) "MỚI" else "CŨ"
        val threadLabel = if (onMainThread) "main" else "nền"
        PerfStats.record("khởi động: lên lịch WorkManager", "$flagLabel/$threadLabel", elapsedMs, 1)
    }

    private fun isMainThread(): Boolean = runCatching {
        Looper.myLooper() == Looper.getMainLooper()
    }.getOrDefault(false)
}
