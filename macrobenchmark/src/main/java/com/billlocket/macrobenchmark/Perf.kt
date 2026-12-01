package com.billlocket.macrobenchmark

import android.content.Intent
import android.util.Log
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.TraceSectionMetric
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

/**
 * Shared config for all benchmarks (docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md).
 * Override with instrumentation args, e.g. `-Pandroid.testInstrumentationRunnerArguments.perfCount=50000`.
 *
 * - perfCount       (10000) dataset size: D1=1000, D2=10000, D3=50000
 * - perfSeed        (42)    dataset RNG seed
 * - perfIterations  (10)    iterations per benchmark
 * - perfCompilation (none)  none | full | baseline
 * - perfQuery       (cafe)  search text for S4
 * - perfDeferredStartup (unset) true | false: PerfFlags.deferredStartup for S1/S2 before/after
 */
object Perf {
    const val PACKAGE = "com.billlocket.app"

    // Must match com.billlocket.app.perf.PerfTrace.
    const val APP_ON_CREATE = "perf.app.onCreate"
    const val PAGE = "perf.page"
    const val PAGE_PROCESS = "perf.page.process"
    const val CALENDAR_PROCESS = "perf.calendar.process"
    const val MAP_PROCESS = "perf.map.process"
    const val PERIOD = "perf.period"

    private val args get() = InstrumentationRegistry.getArguments()
    val count: Int get() = args.getString("perfCount")?.toInt() ?: 10_000
    val seed: Long get() = args.getString("perfSeed")?.toLong() ?: 42L
    val iterations: Int get() = args.getString("perfIterations")?.toInt() ?: 10
    val query: String get() = args.getString("perfQuery") ?: "cafe"
    val deferredStartup: Boolean? get() = args.getString("perfDeferredStartup")?.toBooleanStrict()
    val compilationMode: CompilationMode
        get() = when (args.getString("perfCompilation") ?: "none") {
            "full" -> CompilationMode.Full()
            "baseline" -> CompilationMode.Partial(BaselineProfileMode.Require)
            else -> CompilationMode.None()
        }

    private const val SEED_TIMEOUT_MS = 15 * 60 * 1000L
    private const val UI_TIMEOUT_MS = 15_000L

    /** Seeds (or verifies) the dataset and grants runtime permissions so no dialog blocks a run. */
    fun ensureDataset() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        listOf(
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
        ).forEach { device.executeShellCommand("pm grant $PACKAGE $it") }
        device.executeShellCommand("am force-stop $PACKAGE")
        device.executeShellCommand(
            "am start -W -n $PACKAGE/.perf.PerfSeedActivity --ei count $count --el seed $seed --ez confirmWipe true",
        )
        val done = device.wait(Until.hasObject(By.textStartsWith("PERF_SEED_DONE")), SEED_TIMEOUT_MS)
        val status = device.findObject(By.textStartsWith("PERF_SEED"))?.text
        check(done) { "Perf seeding did not finish: $status" }
        Log.i("PerfBenchmark", "dataset ready: $status")
        deferredStartup?.let {
            device.executeShellCommand("am start -W -n $PACKAGE/.perf.PerfControlActivity --ez deferredStartup $it")
        }
        device.executeShellCommand("am force-stop $PACKAGE")
    }

    @OptIn(ExperimentalMetricApi::class)
    fun sections(vararg names: String) = names.map { TraceSectionMetric(it, TraceSectionMetric.Mode.Sum) }

    // The benchmark build also has PerfControlActivity as a LAUNCHER entry, so the default launch intent may open it.
    fun MacrobenchmarkScope.launchHome() =
        startActivityAndWait(Intent(Intent.ACTION_MAIN).setClassName(PACKAGE, "$PACKAGE.MainActivity"))

    fun MacrobenchmarkScope.waitForHome() {
        check(device.wait(Until.hasObject(By.res("home_list")), UI_TIMEOUT_MS)) { "Home list not shown" }
    }

    fun MacrobenchmarkScope.openSearch() {
        device.findObject(By.res("home_search")).click()
        check(device.wait(Until.hasObject(By.res("search_results")), UI_TIMEOUT_MS)) { "Search screen not shown" }
        device.waitForIdle()
    }

    fun MacrobenchmarkScope.openTab(route: String) {
        device.findObject(By.res("nav_$route")).click()
        device.waitForIdle()
    }
}
