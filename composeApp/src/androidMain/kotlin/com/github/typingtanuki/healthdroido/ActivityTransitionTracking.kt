package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionEvent
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity

private const val MOTION_PREFS = "location_tracking"
private const val MOTION_ACTIVE_KEY = "motion_active"
private const val MOTION_REGISTERED_KEY = "motion_transition_registered"
private const val MOTION_PENDING_KEY = "motion_transition_pending"
private const val MOTION_REQUEST_CODE = 4207

internal object ActivityTransitionTracking {
    fun permissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    fun registered(context: Context): Boolean =
        permissionGranted(context) &&
            context.getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE).getBoolean(MOTION_REGISTERED_KEY, false)

    fun active(context: Context): Boolean =
        registered(context) &&
            context.getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE).getBoolean(MOTION_ACTIVE_KEY, false)

    fun registrationPending(context: Context): Boolean =
        permissionGranted(context) &&
            context.getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE).getBoolean(MOTION_PENDING_KEY, false)

    fun enable(context: Context) {
        if (!permissionGranted(context) || registered(context) || registrationPending(context)) return
        context
            .getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(MOTION_PENDING_KEY, true)
            .apply()
        val transitions =
            listOf(
                DetectedActivity.WALKING,
                DetectedActivity.RUNNING,
                DetectedActivity.ON_BICYCLE,
            ).flatMap { activity ->
                listOf(
                    ActivityTransition
                        .Builder()
                        .setActivityType(activity)
                        .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                        .build(),
                    ActivityTransition
                        .Builder()
                        .setActivityType(activity)
                        .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT)
                        .build(),
                )
            } +
                ActivityTransition
                    .Builder()
                    .setActivityType(DetectedActivity.STILL)
                    .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                    .build()
        val request =
            runCatching {
                ActivityRecognition
                    .getClient(context)
                    .requestActivityTransitionUpdates(
                        ActivityTransitionRequest(transitions),
                        transitionPendingIntent(context),
                    )
            }.getOrElse {
                context
                    .getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(MOTION_PENDING_KEY, false)
                    .putBoolean(MOTION_REGISTERED_KEY, false)
                    .apply()
                LocationTrackingStore.syncService(context)
                return
            }
        request.addOnCompleteListener { task ->
            context
                .getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(MOTION_PENDING_KEY, false)
                .putBoolean(MOTION_REGISTERED_KEY, task.isSuccessful)
                .apply()
            LocationTrackingStore.syncService(context)
        }
    }

    fun disable(context: Context) {
        context
            .getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(MOTION_PENDING_KEY, false)
            .putBoolean(MOTION_REGISTERED_KEY, false)
            .putBoolean(MOTION_ACTIVE_KEY, false)
            .apply()
        runCatching {
            ActivityRecognition.getClient(context).removeActivityTransitionUpdates(transitionPendingIntent(context))
        }
    }

    fun update(
        context: Context,
        events: List<ActivityTransitionEvent>,
    ) {
        if (!LocationTrackingStore.enabled(context)) return
        val prefs = context.getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
        var active = prefs.getBoolean(MOTION_ACTIVE_KEY, false)
        events.forEach { event ->
            val entering = event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER
            when {
                event.activityType == DetectedActivity.STILL && entering -> active = false
                event.activityType != DetectedActivity.STILL && entering -> active = true
            }
        }
        if (active != prefs.getBoolean(MOTION_ACTIVE_KEY, false)) {
            prefs.edit().putBoolean(MOTION_ACTIVE_KEY, active).apply()
            LocationTrackingStore.syncService(context)
        }
    }

    private fun transitionPendingIntent(context: Context) =
        PendingIntent.getBroadcast(
            context,
            MOTION_REQUEST_CODE,
            Intent(context, ActivityTransitionReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (!ActivityTransitionResult.hasResult(intent)) return
        val result = ActivityTransitionResult.extractResult(intent) ?: return
        ActivityTransitionTracking.update(context, result.transitionEvents)
    }
}
