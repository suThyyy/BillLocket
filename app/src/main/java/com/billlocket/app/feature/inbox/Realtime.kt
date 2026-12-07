package com.billlocket.app.feature.inbox

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.billlocket.app.MainActivity
import com.billlocket.app.R
import com.billlocket.app.feature.friends.FriendsRepository
import com.billlocket.app.feature.friends.FriendsView
import com.billlocket.app.feature.friends.parseIsoMillis
import com.billlocket.app.feature.sharebill.ShareBillRepository
import com.billlocket.app.locale.localizedContext
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.SYNC_WORK_TAG
import com.billlocket.app.network.SessionManager
import com.billlocket.app.network.toJsonBody
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import com.billlocket.app.widget.WIDGET_ACTION_EXTRA
import com.billlocket.app.widget.WIDGET_ID_EXTRA
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject

const val ACTION_OPEN_SHARE_BILL = "open_share_bill"
const val ACTION_OPEN_FRIENDS = "open_friends"

/** System notifications on the "Bạn bè & chia bill" channel. Grouped by `type`, replaced per `type:entityId`. */
@Singleton
class SocialNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    fun canPost(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(type: String, entityId: String, title: String, body: String) {
        if (!canPost()) return
        val localized = context.localizedContext()
        ensureChannel(localized)
        val collapseKey = "$type:$entityId"
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(WIDGET_ACTION_EXTRA, if (NotificationTypes.isBill(type)) ACTION_OPEN_SHARE_BILL else ACTION_OPEN_FRIENDS)
            .putExtra(WIDGET_ID_EXTRA, entityId)
        val pending = PendingIntent.getActivity(context, collapseKey.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_default)
            .setContentTitle(title.ifBlank { localized.getString(R.string.social_channel_name) })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setGroup("billlocket.$type")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(collapseKey, NOTIFICATION_ID, notification) }
    }

    private fun ensureChannel(localized: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).deleteNotificationChannel(LEGACY_CHANNEL_ID)
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, localized.getString(R.string.social_channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
                    enableVibration(true)
                    description = localized.getString(R.string.social_channel_desc)
                },
            )
        }
    }

    private companion object {
        // Android never raises the importance of an existing channel, so the heads-up version needs a new id.
        const val LEGACY_CHANNEL_ID = "billlocket_social"
        const val CHANNEL_ID = "billlocket_social_v2"
        const val NOTIFICATION_ID = 7001
    }
}

/** Without app/google-services.json Firebase never initialises; every FCM call goes through this check. */
fun isPushConfigured(context: Context): Boolean = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

/** PUT/DELETE `/devices/fcm-token` (HOP-DONG-API §5). The last registered token is kept to unregister on logout. */
@Singleton
class DeviceTokenRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    private val http: BackendHttp,
) {
    private val preferences = context.getSharedPreferences("billlocket.push", Context.MODE_PRIVATE)

    suspend fun registerCurrent() {
        if (!isPushConfigured(context)) return
        currentToken()?.let { register(it) }
    }

    suspend fun register(token: String) {
        val body = JSONObject().put("token", token).put("platform", "android").put("appId", context.packageName)
        try {
            http.expectSuccess(http.request("devices/fcm-token").put(body.toJsonBody()).build())
            preferences.edit().putString(KEY_TOKEN, token).apply()
        } catch (_: BackendException) {
        }
    }

    /** Must run while the JWT is still valid (before tokens are cleared). */
    suspend fun unregister() {
        val token = preferences.getString(KEY_TOKEN, null) ?: return
        try {
            http.execute(http.request("devices/fcm-token").delete(JSONObject().put("token", token).toJsonBody()).build())
        } catch (_: BackendException) {
        }
        preferences.edit().remove(KEY_TOKEN).apply()
    }

    private suspend fun currentToken(): String? = suspendCancellableCoroutine { continuation ->
        runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (continuation.isActive) continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }.onFailure { if (continuation.isActive) continuation.resume(null) }
    }

    private companion object {
        const val KEY_TOKEN = "fcm_token"
    }
}

/**
 * N5 switch. CŨ (`pushInsteadOfPolling=false`): a 30 s polling loop of [NotificationPollWorker].
 * MỚI: no polling; FCM data messages arrive in [BillLocketMessagingService]. Re-evaluated on login/logout
 * and whenever PerfControlActivity flips the flag.
 */
@Singleton
class RealtimeSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val session: SessionManager,
    private val devices: DeviceTokenRegistrar,
    private val inbox: InboxRepository,
    private val friends: FriendsRepository,
    private val bills: ShareBillRepository,
    private val notifier: SocialNotifier,
) {
    private var scope: CoroutineScope? = null

    fun start(scope: CoroutineScope) {
        this.scope = scope
        scope.launch { session.signedIn.collect { apply() } }
    }

    fun apply() {
        val signedIn = session.signedIn.value
        when {
            !signedIn -> NotificationPollWorker.cancel(context)
            PerfFlags.pushInsteadOfPolling -> {
                NotificationPollWorker.cancel(context)
                scope?.launch { devices.registerCurrent() }
            }
            else -> NotificationPollWorker.schedule(context, initialDelaySeconds = 0)
        }
    }

    /** One polling round (CŨ): `If-None-Match` always, as the old client would after the first answer. */
    suspend fun pollOnce() {
        val started = SystemClock.elapsedRealtime()
        val sync = inbox.refresh(PerfFlags.SyncMode.ETAG)
        val status = if (sync.report.notModified) "304" else "200"
        PerfStats.record("N5 poll [$status] ${sync.report.bodyBytes} B", "CŨ", SystemClock.elapsedRealtime() - started, sync.report.bodyBytes.toInt())
        sync.newUnread.forEach { notifier.show(it.type, it.entityId, it.title, it.body) }
    }

    /** MỚI: show the data message, then refresh the matching first page with `If-None-Match`. */
    suspend fun onPush(data: Map<String, String>) {
        val receivedAt = System.currentTimeMillis()
        val type = data["type"].orEmpty()
        val entityId = data["entityId"].orEmpty()
        val title = data["title"] ?: data["actorName"].orEmpty()
        val body = data["body"] ?: pushBody(type, data)
        notifier.show(type, entityId, title, body)
        runCatching {
            when {
                NotificationTypes.isBill(type) -> bills.refresh(PerfFlags.SyncMode.ETAG)
                type == NotificationTypes.FRIEND_REQUEST -> friends.refresh(FriendsView.INCOMING, PerfFlags.SyncMode.ETAG)
                type == NotificationTypes.FRIEND_ACCEPTED -> {
                    friends.refresh(FriendsView.FRIENDS, PerfFlags.SyncMode.ETAG)
                    friends.refresh(FriendsView.OUTGOING, PerfFlags.SyncMode.ETAG)
                }
            }
            inbox.refresh(PerfFlags.SyncMode.ETAG)
        }
        // Latency = arrival - server createdAt (from the push data since be@f40b7e3; falls back to the refreshed inbox). Clock skew applies.
        val createdAt = data["createdAt"]?.let { parseIsoMillis(it) }
            ?: data["notificationId"]?.let { inbox.find(it)?.createdAt }
        PerfStats.record("N5 push $type", "MỚI", createdAt?.let { (receivedAt - it).coerceAtLeast(0) } ?: -1, 0)
    }

    private fun pushBody(type: String, data: Map<String, String>): String {
        val localized = context.localizedContext()
        val actor = data["actorName"].orEmpty()
        return when (type) {
            NotificationTypes.FRIEND_REQUEST -> localized.getString(R.string.push_friend_request, actor)
            NotificationTypes.FRIEND_ACCEPTED -> localized.getString(R.string.push_friend_accepted, actor)
            NotificationTypes.BILL_ADDED -> localized.getString(R.string.push_bill_added, actor)
            NotificationTypes.BILL_CLAIMED_PAID -> localized.getString(R.string.push_bill_claimed_paid, actor)
            NotificationTypes.BILL_CONFIRMED -> localized.getString(R.string.push_bill_confirmed, actor)
            else -> actor
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RealtimeEntryPoint {
    fun realtimeSync(): RealtimeSync
    fun sessionManager(): SessionManager
    fun deviceTokenRegistrar(): DeviceTokenRegistrar
}

fun realtimeEntryPoint(context: Context): RealtimeEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, RealtimeEntryPoint::class.java)

/** N5 CŨ: OneTimeWork that re-enqueues itself 30 s later (needs network). Tagged `sync` so logout cancels it. */
class NotificationPollWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entry = realtimeEntryPoint(applicationContext)
        if (!entry.sessionManager().signedIn.value || PerfFlags.pushInsteadOfPolling) return Result.success()
        try {
            entry.realtimeSync().pollOnce()
        } catch (_: BackendException) {
        }
        if (entry.sessionManager().signedIn.value && !PerfFlags.pushInsteadOfPolling) schedule(applicationContext, POLL_INTERVAL_SECONDS)
        return Result.success()
    }

    companion object {
        const val POLL_INTERVAL_SECONDS = 30L
        private const val UNIQUE_NAME = "notifications-poll"

        fun schedule(context: Context, initialDelaySeconds: Long) {
            val request = OneTimeWorkRequestBuilder<NotificationPollWorker>()
                .setInitialDelay(initialDelaySeconds, TimeUnit.SECONDS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .addTag(SYNC_WORK_TAG)
                .build()
            runCatching { WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request) }
        }

        fun cancel(context: Context) {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME) }
        }
    }
}
