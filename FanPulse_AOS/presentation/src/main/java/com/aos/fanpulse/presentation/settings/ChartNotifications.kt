package com.aos.fanpulse.presentation.settings

import com.google.firebase.messaging.FirebaseMessaging

private const val TOPIC = "fanpulse_charts"

// FCM queues topic changes even if the screen is closed before they complete.
fun syncChartNotifications(enabled: Boolean, onFailure: () -> Unit) {
    val messaging = FirebaseMessaging.getInstance()
    val task = if (enabled) messaging.subscribeToTopic(TOPIC) else messaging.unsubscribeFromTopic(TOPIC)
    task.addOnFailureListener { onFailure() }
}
