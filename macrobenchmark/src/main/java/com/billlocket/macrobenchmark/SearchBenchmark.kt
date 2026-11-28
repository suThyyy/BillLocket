package com.billlocket.macrobenchmark

import com.billlocket.macrobenchmark.Perf.launchHome
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import com.billlocket.macrobenchmark.Perf.openSearch
import com.billlocket.macrobenchmark.Perf.waitForHome
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalMetricApi::class)
class SearchBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Before fun dataset() = Perf.ensureDataset()

    /** S4: type the query and wait for matching results (includes the 250 ms input debounce). */
    @Test
    fun searchQuery() = rule.measureRepeated(
        packageName = Perf.PACKAGE,
        metrics = Perf.sections(Perf.PAGE, Perf.PAGE_PROCESS) + MemoryUsageMetric(MemoryUsageMetric.Mode.Max),
        compilationMode = Perf.compilationMode,
        iterations = Perf.iterations,
        setupBlock = {
            killProcess()
            launchHome()
            waitForHome()
            openSearch()
            // Start from an empty result list so the measured block can wait for *new* matches.
            device.findObject(By.res("search_input")).text = NO_MATCH
            check(device.wait(Until.gone(matchingRow), 30_000)) { "no-match query did not clear results" }
        },
    ) {
        // Debounce (250 ms) -> repository.page() -> matching rows rendered. The loading bar is too
        // short-lived for UiAutomator's ~1 s polling, so wait on the rendered result instead.
        device.findObject(By.res("search_input")).text = Perf.query
        check(device.wait(Until.hasObject(matchingRow), 30_000)) { "search results never appeared" }
        device.waitForIdle()
    }

    private val matchingRow
        get() = By.res("search_results").hasDescendant(By.textContains(Perf.query.drop(1)))

    private companion object {
        const val NO_MATCH = "zzqxnomatch"
    }

    /** S3: fling the result list (up to 200 rows) - the longest list in the app. */
    @Test
    fun scrollResults() = rule.measureRepeated(
        packageName = Perf.PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = Perf.compilationMode,
        iterations = Perf.iterations,
        setupBlock = {
            killProcess()
            launchHome()
            waitForHome()
            openSearch()
        },
    ) {
        val list = device.findObject(By.res("search_results"))
        list.setGestureMargin(device.displayWidth / 5)
        repeat(3) {
            list.fling(Direction.DOWN)
            device.waitForIdle()
        }
        repeat(3) {
            list.fling(Direction.UP)
            device.waitForIdle()
        }
    }
}
