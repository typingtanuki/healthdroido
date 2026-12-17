package com.github.typingtanuki.healthdroido

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.graphics.drawable.Icon

internal fun Notification.Builder.setAppNotificationIcon(context: Context): Notification.Builder {
    val appIconResource = context.applicationInfo.icon
    return setSmallIcon(appIconResource)
        .setLargeIcon(Icon.createWithResource(context, appIconResource))
}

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

    fun createChannel(
        manager: NotificationManager,
        id: String,
        name: String,
        importance: Int,
        group: String,
    ) {
        manager.createNotificationChannel(
            NotificationChannel(id, name, importance).apply { setGroup(group) },
        )
    }
}
