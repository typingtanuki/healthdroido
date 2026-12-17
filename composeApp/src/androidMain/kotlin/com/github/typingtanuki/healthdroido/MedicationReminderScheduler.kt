package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

private const val REMINDER_CHANNEL = "medication_reminders"
private const val REMINDER_ACTION = "com.github.typingtanuki.healthdroido.medication.REMINDER"
private const val EXTRA_ENTRY_ID = "entry_id"
private const val EXTRA_TIME = "time"
private const val EXTRA_DATE = "date"
private const val EXTRA_TRIGGER_AT = "trigger_at"

fun shouldPostMedicationReminder(
    alreadyDelivered: Boolean,
    notificationsEnabled: Boolean,
): Boolean = !alreadyDelivered && notificationsEnabled

object MedicationReminderScheduler {
    fun notificationsEnabled(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    manager.getNotificationChannel(REMINDER_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
            ) &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            )
    }

    fun cancel(
        context: Context,
        entry: MedicationEntry,
    ) {
        entry.reminderPlan?.times?.forEach { cancel(context, entry.id, it) }
    }

    fun sync(
        context: Context,
        old: MedicationEntry,
        updated: MedicationEntry,
    ) {
        val times = (old.reminderPlan?.times.orEmpty() + updated.reminderPlan?.times.orEmpty()).distinct()
        times.forEach { cancel(context, updated.id, it) }
        val plan = updated.reminderPlan ?: return
        if (updated.useStatus != MedicationUseStatus.Current ||
            updated.remindersPaused ||
            !notificationsEnabled(context)
        ) {
            return
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = LocalDate.parse(plan.startDate)
        val end = LocalDate.parse(plan.endDate)
        if (today.isAfter(end)) return
        plan.times.forEach { time ->
            var date = if (today.isBefore(start)) start else today
            var trigger = date.atTime(LocalTime.parse(time)).atZone(zone)
            if (!trigger.isAfter(java.time.ZonedDateTime.now(zone))) {
                date = date.plusDays(1)
                trigger = date.atTime(LocalTime.parse(time)).atZone(zone)
            }
            if (!date.isAfter(end)) schedule(context, updated, time, date, trigger.toInstant().toEpochMilli())
        }
    }

    fun rescheduleAll(context: Context) {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val prefs = context.getSharedPreferences("medication_notebook", Context.MODE_PRIVATE)
        prefs
            .edit()
            .also { editor ->
                prefs.all.keys
                    .filter { key ->
                        key.startsWith("reminder_delivered|") &&
                            runCatching {
                                LocalDate
                                    .parse(
                                        key.split('|')[2],
                                    ).isBefore(LocalDate.now(zone).minusDays(1))
                            }.getOrDefault(true)
                    }.forEach(editor::remove)
            }.apply()
        MedicationNotebookStore.entries(context).forEach { entry ->
            missedMedicationReminderOccurrences(entry, now, zone).forEach { (date, time) ->
                val id = token(entry.id)
                val key = deliveredKey(id, date, time)
                synchronized(this) {
                    if (!shouldPostMedicationReminder(
                            prefs.getBoolean(key, false),
                            notificationsEnabled(context),
                        )
                    ) {
                        return@synchronized
                    }
                    ensureChannel(context)
                    postNotification(context, entry, id, time)
                    prefs.edit().putBoolean(key, true).apply()
                }
            }
            sync(context, entry, entry)
        }
    }

    internal fun deliver(
        context: Context,
        intent: Intent,
    ) {
        val idToken = intent.getStringExtra(EXTRA_ENTRY_ID) ?: return
        val time = intent.getStringExtra(EXTRA_TIME) ?: return
        val dateText = intent.getStringExtra(EXTRA_DATE) ?: return
        val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
        val entry = MedicationNotebookStore.entries(context).firstOrNull { token(it.id) == idToken } ?: return
        val plan = entry.reminderPlan ?: return
        val date = runCatching { LocalDate.parse(dateText) }.getOrNull() ?: return
        if (time !in plan.times || !medicationReminderEligible(entry, date)) return

        val now = System.currentTimeMillis()
        if (medicationReminderWasNotifiedInTime(now, triggerAt) && notificationsEnabled(context)) {
            val prefs = context.getSharedPreferences("medication_notebook", Context.MODE_PRIVATE)
            val key = deliveredKey(idToken, date, time)
            synchronized(this) {
                if (shouldPostMedicationReminder(prefs.getBoolean(key, false), notificationsEnabled(context))) {
                    postNotification(context, entry, idToken, time)
                    prefs.edit().putBoolean(key, true).apply()
                }
            }
        }
        sync(context, entry, entry)
    }

    private fun schedule(
        context: Context,
        entry: MedicationEntry,
        time: String,
        date: LocalDate,
        triggerAt: Long,
    ) {
        ensureChannel(context)
        val intent =
            reminderIntent(context, entry.id, time).apply {
                putExtra(EXTRA_DATE, date.toString())
                putExtra(EXTRA_TRIGGER_AT, triggerAt)
            }
        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        context
            .getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun cancel(
        context: Context,
        id: String,
        time: String,
    ) {
        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                reminderIntent(context, id, time),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun reminderIntent(
        context: Context,
        id: String,
        time: String,
    ) = Intent(context, MedicationReminderReceiver::class.java)
        .setAction(REMINDER_ACTION)
        .setData(Uri.parse("healthdroido://medication/${token(id)}/${time.replace(':', '-')}"))
        .putExtra(EXTRA_ENTRY_ID, token(id))
        .putExtra(EXTRA_TIME, time)

    private fun token(id: String): String = UUID.nameUUIDFromBytes(id.toByteArray(Charsets.UTF_8)).toString()

    private fun deliveredKey(
        id: String,
        date: LocalDate,
        time: String,
    ) = "reminder_delivered|$id|$date|$time"

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            NotificationCategories.createGroups(manager)
            NotificationCategories.createChannel(
                manager,
                REMINDER_CHANNEL,
                "Medication reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
                NotificationCategories.ALERT,
            )
        }
    }

    private fun postNotification(
        context: Context,
        entry: MedicationEntry,
        id: String,
        time: String,
    ) {
        val openNotebook =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(MainActivity.EXTRA_OPEN_MEDICATION_TAB, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification
                .Builder(context, REMINDER_CHANNEL)
                .setContentTitle("Medication reminder")
                .setContentText(entry.name)
                .setAppNotificationIcon(context)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    Notification
                        .Builder(context, REMINDER_CHANNEL)
                        .setContentTitle("Medication reminder")
                        .setContentText("A reminder you set is due.")
                        .setAppNotificationIcon(context)
                        .build(),
                ).setContentIntent(openNotebook)
                .setAutoCancel(true)
                .build()
        context.getSystemService(NotificationManager::class.java).notify("$id:$time", 1, notification)
    }
}

class MedicationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            REMINDER_ACTION -> MedicationReminderScheduler.deliver(context, intent)
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            -> MedicationReminderScheduler.rescheduleAll(context)
        }
    }
}
