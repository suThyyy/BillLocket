package com.billlocket.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import com.billlocket.app.domain.port.WidgetUpdatePort
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

class BillLocketWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadLatestTransactionData(context)
        provideContent {
            LatestTransactionContent(context, data)
        }
    }
}

class BillLocketWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BillLocketWidget()
}

@Singleton
class AndroidWidgetUpdatePort @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetUpdatePort {
    override suspend fun requestRefresh(): Outcome<Unit> {
        val mode = PerfFlags.saveLabel
        val started = System.nanoTime()
        val outcome = try {
            LatestTransactionWidget().updateAll(context)
            TodayRecapWidget().updateAll(context)
            WeeklyRecapWidget().updateAll(context)
            BillLocketWidget().updateAll(context)
            Outcome.Success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            Outcome.Failure(DomainFailure.StorageUnavailable("widget_refresh"))
        }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        PerfStats.record("làm mới widget", mode, elapsedMs, installedWidgetCount(context))
        return outcome
    }

    private fun installedWidgetCount(context: Context): Int = runCatching {
        val manager = AppWidgetManager.getInstance(context) ?: return 0
        WIDGET_RECEIVERS.sumOf { receiver ->
            manager.getAppWidgetIds(ComponentName(context, receiver)).size
        }
    }.getOrDefault(0)

    private companion object {
        val WIDGET_RECEIVERS = listOf(
            LatestTransactionWidgetReceiver::class.java,
            TodayRecapWidgetReceiver::class.java,
            WeeklyRecapWidgetReceiver::class.java,
            BillLocketWidgetReceiver::class.java,
        )
    }
}
