package com.billlocket.app.feature.inbox

import com.billlocket.app.perf.PerfFlags
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking

/** FCM entry (N5 MỚI). Only `data` messages are used (HOP-DONG-API §5). Never reached without google-services.json. */
class BillLocketMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val entry = realtimeEntryPoint(this)
        if (!entry.sessionManager().signedIn.value) return
        runBlocking { entry.deviceTokenRegistrar().register(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val entry = realtimeEntryPoint(this)
        // In CŨ mode polling owns the inbox; showing pushes too would double every notification.
        if (!entry.sessionManager().signedIn.value || !PerfFlags.pushInsteadOfPolling) return
        if (message.data.isEmpty()) return
        // onMessageReceived runs on a background thread and has ~20 s before the process may be killed.
        runBlocking { entry.realtimeSync().onPush(message.data) }
    }
}
