package com.billlocket.macrobenchmark

import com.billlocket.macrobenchmark.Perf.launchHome
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import com.billlocket.macrobenchmark.Perf.waitForHome
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** S1 (cold) / S2 (warm): launcher -> Home fully drawn (ReportDrawnWhen in HomeScreen). */
@RunWith(Parameterized::class)
@OptIn(ExperimentalMetricApi::class)
class StartupBenchmark(private val mode: StartupMode) {
    @get:Rule val rule = MacrobenchmarkRule()

    @Before fun dataset() = Perf.ensureDataset()

    @Test
    fun startup() = rule.measureRepeated(
        packageName = Perf.PACKAGE,
        metrics = listOf(StartupTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)) +
            Perf.sections(Perf.APP_ON_CREATE, Perf.PAGE, Perf.PAGE_PROCESS, Perf.CALENDAR_PROCESS),
        compilationMode = Perf.compilationMode,
        startupMode = mode,
        iterations = Perf.iterations,
        setupBlock = { pressHome() },
    ) {
        launchHome()
        waitForHome()
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun modes() = listOf(StartupMode.COLD, StartupMode.WARM)
    }
}
