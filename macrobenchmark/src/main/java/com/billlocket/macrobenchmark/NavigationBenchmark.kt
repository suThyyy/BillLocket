package com.billlocket.macrobenchmark

import com.billlocket.macrobenchmark.Perf.launchHome
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import com.billlocket.macrobenchmark.Perf.openTab
import com.billlocket.macrobenchmark.Perf.waitForHome
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalMetricApi::class)
class NavigationBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Before fun dataset() = Perf.ensureDataset()

    /** S5 + S6: Home -> Statistics -> Map -> Home. */
    @Test
    fun tabs() = rule.measureRepeated(
        packageName = Perf.PACKAGE,
        metrics = listOf(FrameTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)) +
            Perf.sections(Perf.PERIOD, Perf.PAGE, Perf.PAGE_PROCESS, Perf.MAP_PROCESS, Perf.CALENDAR_PROCESS),
        compilationMode = Perf.compilationMode,
        iterations = Perf.iterations,
        setupBlock = {
            killProcess()
            launchHome()
            waitForHome()
        },
    ) {
        openTab("statistics")
        openTab("map")
        openTab("home")
        waitForHome()
    }

    /** Home screen fling (calendar + selected-day list). */
    @Test
    fun scrollHome() = rule.measureRepeated(
        packageName = Perf.PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = Perf.compilationMode,
        iterations = Perf.iterations,
        setupBlock = {
            killProcess()
            launchHome()
            waitForHome()
        },
    ) {
        val list = device.findObject(By.res("home_list"))
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(Direction.DOWN)
        device.waitForIdle()
        list.fling(Direction.UP)
        device.waitForIdle()
    }
}
