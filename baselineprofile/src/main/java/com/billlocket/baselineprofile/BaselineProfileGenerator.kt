package com.billlocket.baselineprofile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Critical user journey for the Baseline Profile: cold start to a populated Home, scroll Home,
 * search "cafe", open Statistics (Insights). Same seeding and resource ids as `:macrobenchmark` Perf.kt.
 *
 * Args: perfCount (1000), perfSeed (42), perfQuery (cafe).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    private val args get() = InstrumentationRegistry.getArguments()
    private val count get() = args.getString("perfCount")?.toInt() ?: 1_000
    private val seed get() = args.getString("perfSeed")?.toLong() ?: 42L
    private val query get() = args.getString("perfQuery") ?: "cafe"

    @Test
    fun generate() {
        ensureDataset()
        rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait(Intent(Intent.ACTION_MAIN).setClassName(PACKAGE, "$PACKAGE.MainActivity"))
            waitFor("home_list")
            scrollHome()
            search()
            openTab("statistics")
        }
    }

    private fun MacrobenchmarkScope.scrollHome() {
        val list = device.findObject(By.res("home_list"))
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(Direction.DOWN)
        device.waitForIdle()
        list.fling(Direction.UP)
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.search() {
        device.findObject(By.res("home_search")).click()
        waitFor("search_input")
        device.findObject(By.res("search_input")).text = query
        device.wait(Until.hasObject(By.res("search_results").hasDescendant(By.textContains(query.drop(1)))), UI_TIMEOUT_MS)
        device.findObject(By.res("search_results"))?.fling(Direction.DOWN)
        device.waitForIdle()
        // First back may only close the keyboard.
        repeat(2) { if (!device.hasObject(By.res("home_list"))) device.pressBack() }
        waitFor("home_list")
    }

    private fun MacrobenchmarkScope.openTab(route: String) {
        device.findObject(By.res("nav_$route")).click()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.waitFor(res: String) {
        check(device.wait(Until.hasObject(By.res(res)), UI_TIMEOUT_MS)) { "$res not shown" }
    }

    private fun ensureDataset() {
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
        // The plugin's nonMinifiedRelease variant may not contain PerfSeedActivity; then the profile is
        // collected on an empty database, which still covers the startup path measured by StartupBenchmark.
        val started = device.wait(Until.hasObject(By.textStartsWith("PERF_SEED")), SEED_START_TIMEOUT_MS)
        if (started) {
            check(device.wait(Until.hasObject(By.textStartsWith("PERF_SEED_DONE")), SEED_TIMEOUT_MS)) {
                "Perf seeding did not finish: ${device.findObject(By.textStartsWith("PERF_SEED"))?.text}"
            }
        } else {
            android.util.Log.w("BaselineProfile", "PerfSeedActivity not available; generating on an empty database")
        }
        device.executeShellCommand("am force-stop $PACKAGE")
    }

    private companion object {
        const val PACKAGE = "com.billlocket.app"
        const val UI_TIMEOUT_MS = 15_000L
        const val SEED_TIMEOUT_MS = 15 * 60 * 1000L
        const val SEED_START_TIMEOUT_MS = 20_000L
    }
}
