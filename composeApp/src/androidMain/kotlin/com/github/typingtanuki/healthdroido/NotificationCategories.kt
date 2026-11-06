package com.github.typingtanuki.healthdroido

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager

internal object NotificationCategories {
    const val TRACKING = "tracking"
    const val ALERT = "alert"
    const val PROGRESS = "progress"

    fun createGroups(manager: NotificationManager) {
        manager.createNotificationChannelGroups(
            listOf(
                NotificationChannelGroup(TRACKING, "Tracking"),
                NotificationChannelGroup(ALERT, "Alert"),
                NotificationChannelGroup(PROGRESS, "Progress"),
            ),
        )
    }

    fun createChannel(manager: NotificationManager, id: String, name: String, importance: Int, group: String) {
        manager.createNotificationChannel(
            NotificationChannel(id, name, importance).apply { setGroup(group) },
        )
    }
}
