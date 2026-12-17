package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject

private const val TRACKING_PREFS = "location_tracking"
private const val POINTS_KEY = "points"
private const val ACTIVITIES_KEY = "activities"
private const val LAST_ANALYSIS_KEY = "last_analysis"
private const val START_ACTION = "com.github.typingtanuki.healthdroido.location.START"
private const val STOP_ACTION = "com.github.typingtanuki.healthdroido.location.STOP"
private const val WEATHER_SAMPLE_INTERVAL_MILLIS = 60 * 60_000L
private const val BAROMETER_SAMPLE_WINDOW_MILLIS = 10_000L

private fun serializeTrackPoints(points: List<TrackPoint>) =
    JSONArray()
        .apply {
            points.forEach { point ->
                put(
                    JSONObject()
                        .put("lat", point.latitude)
                        .put("lon", point.longitude)
                        .put("time", point.timeMillis)
                        .put("handled", point.handled)
                        .apply {
                            point.altitudeMeters?.let { put("altitude", it) }
                            point.accuracyMeters?.let { put("accuracy", it) }
                        },
                )
            }
        }.toString()

private fun serializeActivities(activities: List<AutoActivity>) =
    JSONArray()
        .apply {
            activities.forEach { activity ->
                put(
                    JSONObject()
                        .put("id", activity.id)
                        .put("type", activity.type)
                        .put("start", activity.startMillis)
                        .put("end", activity.endMillis)
                        .put("distance", activity.distanceMeters)
                        .put("status", activity.status.name)
                        .put("manual", activity.isManual)
                        .put("contextNote", activity.contextNote)
                        .put(
                            "graphSamples",
                            JSONArray().apply {
                                activity.graphSamples.forEach { sample ->
                                    put(
                                        JSONObject()
                                            .put("time", sample.timeMillis)
                                            .apply {
                                                sample.speedMetersPerSecond?.let { put("speed", it) }
                                                sample.altitudeMeters?.let { put("altitude", it) }
                                            },
                                    )
                                }
                            },
                        ).apply { activity.elevationGainMeters?.let { put("elevation", it) } },
                )
            }
        }.toString()

object LocationTrackingStore {
    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)

    fun running(context: Context) = prefs(context).getBoolean("running", false)

    fun workoutActive(context: Context) = prefs(context).getBoolean("workout_active", false)

    fun lastFix(context: Context): Pair<Long, Float>? {
        val prefs = prefs(context)
        val time = prefs.getLong("last_location_time", 0L)
        return if (time == 0L) null else time to prefs.getFloat("last_location_accuracy", 0f)
    }

    fun clearData(context: Context) {
        prefs(context)
            .edit()
            .putBoolean("enabled", false)
            .putBoolean("running", false)
            .putBoolean("workout_active", false)
            .remove(POINTS_KEY)
            .remove(ACTIVITIES_KEY)
            .remove(LAST_ANALYSIS_KEY)
            .remove("last_location_time")
            .remove("last_location_accuracy")
            .apply()
        ActivityTransitionTracking.disable(context)
        WeatherContextStore.clear(context)
        syncService(context)
    }

    internal fun validPoints(context: Context) = validArray(prefs(context).getString(POINTS_KEY, "[]"))

    internal fun points(context: Context): List<TrackPoint> =
        decodeArray(prefs(context).getString(POINTS_KEY, "[]")) { item ->
            TrackPoint(
                item.getDouble("lat"),
                item.getDouble("lon"),
                item.getLong("time"),
                item.optDouble("altitude", Double.NaN).takeIf { it.isFinite() },
                item.optBoolean("handled", false),
                item.optDouble("accuracy", Double.NaN).takeIf { it.isFinite() }?.toFloat(),
            )
        }.orEmpty()

    fun activities(context: Context): List<AutoActivity> =
        decodeArray(prefs(context).getString(ACTIVITIES_KEY, "[]")) { item ->
            AutoActivity(
                item.getString("id"),
                item.getString("type"),
                item.getLong("start"),
                item.getLong("end"),
                item.getDouble("distance"),
                elevationGainMeters = item.optDouble("elevation", Double.NaN).takeIf { it.isFinite() },
                status =
                    runCatching { AutoActivityStatus.valueOf(item.optString("status")) }
                        .getOrDefault(AutoActivityStatus.Pending),
                isManual = item.optBoolean("manual", false),
                contextNote = item.optString("contextNote", ""),
                graphSamples =
                    item
                        .optJSONArray("graphSamples")
                        ?.let { samples ->
                            (0 until samples.length()).mapNotNull { index ->
                                runCatching {
                                    val sample = samples.getJSONObject(index)
                                    AutoActivityGraphSample(
                                        sample.getLong("time"),
                                        sample.optDouble("speed", Double.NaN).takeIf { it.isFinite() },
                                        sample.optDouble("altitude", Double.NaN).takeIf { it.isFinite() },
                                    )
                                }.getOrNull()
                            }
                        }.orEmpty(),
            )
        }.orEmpty().sortedByDescending { it.startMillis }

    fun addActivity(
        context: Context,
        activity: AutoActivity,
    ) {
        saveActivities(context, activities(context) + activity, listOf(activity))
    }

    fun updateActivity(
        context: Context,
        updated: AutoActivity,
    ) {
        val current = activities(context)
        saveActivities(
            context,
            current.map { if (it.id == updated.id) updated else it },
            current.filter { it.id == updated.id } + updated,
        )
    }

    fun deleteActivity(
        context: Context,
        id: String,
    ) {
        val current = activities(context)
        saveActivities(context, current.filterNot { it.id == id }, current.filter { it.id == id })
    }

    private fun saveActivities(
        context: Context,
        activities: List<AutoActivity>,
        pointsForActivities: List<AutoActivity>,
    ) {
        val prefs = prefs(context)
        if (!validArray(prefs.getString(ACTIVITIES_KEY, "[]")) ||
            (pointsForActivities.isNotEmpty() && !validArray(prefs.getString(POINTS_KEY, "[]")))
        ) {
            return
        }
        val editor =
            prefs
                .edit()
                .putString(ACTIVITIES_KEY, serializeActivities(activities))
        if (pointsForActivities.isNotEmpty()) {
            editor.putString(
                POINTS_KEY,
                serializeTrackPoints(markTrackPointsHandled(points(context), pointsForActivities)),
            )
        }
        editor.apply()
    }

    fun start(
        context: Context,
        workout: Boolean = false,
    ) {
        prefs(context)
            .edit()
            .putBoolean("enabled", true)
            .putBoolean("running", false)
            .putBoolean("workout_active", workout)
            .apply()
        ActivityTransitionTracking.enable(context)
        if (!syncService(context)) {
            writeState(prefs(context), locationTrackingStateAfterStartupFailure())
            ActivityTransitionTracking.disable(context)
        }
    }

    fun endWorkout(context: Context) {
        prefs(context).edit().putBoolean("workout_active", false).apply()
        if (enabled(context)) ActivityTransitionTracking.enable(context)
        if (enabled(context)) syncService(context)
    }

    fun stop(context: Context) {
        prefs(context)
            .edit()
            .putBoolean("enabled", false)
            .putBoolean("running", false)
            .putBoolean("workout_active", false)
            .apply()
        ActivityTransitionTracking.disable(context)
        syncService(context)
    }

    internal fun syncService(context: Context): Boolean {
        val prefs = prefs(context)
        if (!locationTrackingServiceRequired(enabled(context), WeatherContextStore.enabled(context))) {
            prefs
                .edit()
                .putBoolean("running", false)
                .putBoolean("workout_active", false)
                .apply()
            return runCatching {
                context.startService(Intent(context, LocationTrackingService::class.java).setAction(STOP_ACTION))
            }.isSuccess
        }
        return try {
            context.startForegroundService(Intent(context, LocationTrackingService::class.java).setAction(START_ACTION))
            true
        } catch (_: RuntimeException) {
            writeState(prefs, locationTrackingStateAfterStartupFailure())
            false
        }
    }

    private fun writeState(
        prefs: android.content.SharedPreferences,
        state: LocationTrackingState,
    ) {
        prefs
            .edit()
            .putBoolean("enabled", state.enabled)
            .putBoolean("running", state.running)
            .putBoolean("workout_active", state.workoutActive)
            .apply()
    }

    internal fun prefs(context: Context) = context.getSharedPreferences(TRACKING_PREFS, Context.MODE_PRIVATE)

    private fun validArray(json: String?) = runCatching { JSONArray(json ?: "[]") }.isSuccess

    private inline fun <T> decodeArray(
        json: String?,
        decode: (JSONObject) -> T,
    ): List<T>? =
        runCatching {
            val array = JSONArray(json ?: "[]")
            (0 until array.length()).mapNotNull { index ->
                runCatching { decode(array.getJSONObject(index)) }.getOrNull()
            }
        }.getOrNull()
}

class LocationTrackingService :
    Service(),
    LocationListener {
    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private var barometerRegistered = false
    private var barometerPressureHpa: Float? = null
    private var barometerUpdatedAt = 0L
    private var latestWeatherLocation: Location? = null
    private val stopBarometerSample = Runnable { unregisterBarometer() }
    private val barometerListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                barometerPressureHpa = event.values.firstOrNull()?.takeIf { it.isFinite() && it > 0f }
                barometerUpdatedAt = System.currentTimeMillis()
            }

            override fun onAccuracyChanged(
                sensor: Sensor?,
                accuracy: Int,
            ) = Unit
        }
    private var weatherSamplePending = false
    private val finishWeatherSample =
        Runnable {
            weatherSamplePending = false
            unregisterBarometer()
            collectWeather(latestWeatherLocation, System.currentTimeMillis())
        }
    private val handler = Handler(Looper.getMainLooper())
    private val hourlyCheck =
        object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                if (LocationTrackingStore.enabled(this@LocationTrackingService)) {
                    LocationTrackingStore
                        .prefs(this@LocationTrackingService)
                        .edit()
                        .putLong(LAST_ANALYSIS_KEY, now)
                        .apply()
                    analyzeBuffer(now)
                }
                beginWeatherSample()
                handler.postDelayed(this, WEATHER_SAMPLE_INTERVAL_MILLIS)
            }
        }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LocationManager::class.java)
        sensorManager = getSystemService(SensorManager::class.java)
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val activityEnabled = LocationTrackingStore.enabled(this)
        val weatherEnabled = WeatherContextStore.enabled(this)
        val workoutActive = activityEnabled && LocationTrackingStore.workoutActive(this)
        val motionReady =
            ActivityTransitionTracking.registered(this) ||
                ActivityTransitionTracking.registrationPending(this)
        val locationActive =
            activityLocationUpdatesRequired(
                activityEnabled,
                workoutActive,
                ActivityTransitionTracking.active(this),
                motionReady,
            )
        if (!locationTrackingServiceRequired(activityEnabled, weatherEnabled)) {
            stopTracking()
            return START_NOT_STICKY
        }
        try {
            startAsForeground(activityEnabled, weatherEnabled, workoutActive, motionReady)
            locationManager.removeUpdates(this)
            val interval = if (locationActive) locationIntervalMillis(workoutActive) else WEATHER_SAMPLE_INTERVAL_MILLIS
            val providers =
                when {
                    locationActive && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                        listOf(LocationManager.GPS_PROVIDER)
                    locationActive && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                        listOf(LocationManager.NETWORK_PROVIDER)
                    weatherEnabled && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                        listOf(LocationManager.NETWORK_PROVIDER)
                    else -> emptyList()
                }
            providers.forEach { provider ->
                locationManager.requestLocationUpdates(provider, interval, 0f, this)
            }
            LocationTrackingStore
                .prefs(this)
                .edit()
                .putBoolean("running", locationActive)
                .apply()
            handler.removeCallbacks(hourlyCheck)
            if (weatherEnabled) {
                latestWeatherLocation = lastKnownWeatherLocation()
                beginWeatherSample()
            } else {
                weatherSamplePending = false
                handler.removeCallbacks(finishWeatherSample)
                unregisterBarometer()
            }
            handler.postDelayed(hourlyCheck, WEATHER_SAMPLE_INTERVAL_MILLIS)
        } catch (_: SecurityException) {
            LocationTrackingStore
                .prefs(this)
                .edit()
                .putBoolean("enabled", false)
                .apply()
            stopTracking()
        } catch (_: RuntimeException) {
            LocationTrackingStore
                .prefs(this)
                .edit()
                .putBoolean("enabled", false)
                .apply()
            stopTracking()
        }
        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {
        if (!location.hasAccuracy()) return
        val now = System.currentTimeMillis()
        val activityLocationAccepted = isTrackingLocationAccuracyAcceptable(location.accuracy)
        val weatherLocationAccepted =
            WeatherContextStore.enabled(this) &&
                isWeatherLocationAccuracyAcceptable(location.accuracy)
        if (!activityLocationAccepted && !weatherLocationAccepted) return
        if (LocationTrackingStore.enabled(this) &&
            activityLocationAccepted &&
            LocationTrackingStore.validPoints(this)
        ) {
            val prefs = LocationTrackingStore.prefs(this)
            val points =
                LocationTrackingStore.points(this).filter { now - it.timeMillis in 0..86_400_000 } +
                    TrackPoint(
                        location.latitude,
                        location.longitude,
                        location.time,
                        location.altitude.takeIf { location.hasAltitude() },
                        accuracyMeters = location.accuracy,
                    )
            val bounded =
                points
                    .filter {
                        now - it.timeMillis in 0..86_400_000
                    }.distinctBy { it.timeMillis }
                    .sortedBy { it.timeMillis }
            prefs
                .edit()
                .putString(POINTS_KEY, serializeTrackPoints(bounded))
                .putLong("last_location_time", location.time)
                .putFloat("last_location_accuracy", location.accuracy)
                .apply()

            if (now - prefs.getLong(LAST_ANALYSIS_KEY, 0L) >= 5 * 60_000L) {
                prefs.edit().putLong(LAST_ANALYSIS_KEY, now).apply()
                analyzeBuffer(now, bounded)
            }
        }
        if (weatherLocationAccepted) {
            latestWeatherLocation = location
            if (!weatherSamplePending) beginWeatherSample()
        }
    }

    private fun lastKnownWeatherLocation(): Location? =
        locationManager
            .getProviders(true)
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }.filter { location ->
                location.hasAccuracy() &&
                    isWeatherLocationAccuracyAcceptable(location.accuracy) &&
                    System.currentTimeMillis() - location.time in 0..6 * 60 * 60_000L
            }.maxByOrNull { it.time }

    private fun collectWeather(
        location: Location?,
        now: Long,
    ) {
        if (!WeatherContextStore.enabled(this) ||
            location == null ||
            now - location.time !in 0..6 * 60 * 60_000L
        ) {
            return
        }
        val prefs = LocationTrackingStore.prefs(this)
        if (now - prefs.getLong("weather_last_sample_time", 0L) < WEATHER_SAMPLE_INTERVAL_MILLIS) return
        prefs.edit().putLong("weather_last_sample_time", now).apply()
        val pressure = barometerPressureHpa.takeIf { now - barometerUpdatedAt in 0..10 * 60_000L }
        Thread({
            WeatherContextStore.fetchAndSave(applicationContext, location.latitude, location.longitude, now, pressure)
        }, "weather-context-fetch").apply {
            isDaemon = true
            start()
        }
    }

    private fun analyzeBuffer(
        now: Long,
        bufferedPoints: List<TrackPoint>? = null,
    ) {
        val prefs = LocationTrackingStore.prefs(this)
        val points =
            (bufferedPoints ?: LocationTrackingStore.points(this))
                .filter { now - it.timeMillis in 0..86_400_000 }
                .sortedBy { it.timeMillis }
        if (!LocationTrackingStore.validPoints(this) ||
            !runCatching { JSONArray(prefs.getString(ACTIVITIES_KEY, "[]")) }.isSuccess
        ) {
            return
        }
        val existing = LocationTrackingStore.activities(this)
        val detections = detectFinishedActivities(points, now)
        val known = existing.mapTo(mutableSetOf()) { it.id }
        val additions = detections.filterNot { it.id in known }
        if (detections.isNotEmpty()) {
            val editor =
                prefs
                    .edit()
                    .putString(POINTS_KEY, serializeTrackPoints(markTrackPointsHandled(points, detections)))
            if (additions.isNotEmpty()) {
                editor.putString(ACTIVITIES_KEY, serializeActivities(existing + additions))
            }
            editor.apply()
        }
        additions.forEach(::notifyActivityDetected)
    }

    private fun notifyActivityDetected(activity: AutoActivity) {
        val manager = getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled() ||
            (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            )
        ) {
            return
        }
        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(MainActivity.EXTRA_OPEN_DETECTED_TAB, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification
                .Builder(this, "detected_activities")
                .setContentTitle("Activity detected")
                .setContentText("Activity ${activity.type} detected")
                .setAppNotificationIcon(this)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
        manager.notify(activity.id, 1, notification)
    }

    @Suppress("DEPRECATION")
    private fun startAsForeground(
        activityTracking: Boolean,
        weatherTracking: Boolean,
        workoutActive: Boolean,
        motionRecognitionReady: Boolean,
    ) {
        val notification =
            Notification
                .Builder(this, "location_tracking")
                .setContentTitle(
                    when {
                        workoutActive -> "Workout recording is on"
                        activityTracking && weatherTracking -> "Activity and weather tracking are on"
                        activityTracking -> "Activity tracking is on"
                        else -> "Weather collection is on"
                    },
                ).setContentText(
                    when {
                        workoutActive -> "Location is checked about every 30 seconds; battery use is higher"
                        activityTracking && motionRecognitionReady ->
                            "Low-power motion detection starts location updates only during movement"
                        activityTracking -> "Location is checked about every 5 minutes"
                        else -> "Low-power network location is checked about once an hour for weather"
                    },
                ).setAppNotificationIcon(this)
                .setOngoing(true)
                .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(1, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            NotificationCategories.createGroups(manager)
            NotificationCategories.createChannel(
                manager,
                "location_tracking",
                "Activity tracking",
                NotificationManager.IMPORTANCE_LOW,
                NotificationCategories.TRACKING,
            )
            NotificationCategories.createChannel(
                manager,
                "detected_activities",
                "Detected activities",
                NotificationManager.IMPORTANCE_DEFAULT,
                NotificationCategories.ALERT,
            )
        }
    }

    private fun beginWeatherSample() {
        if (!WeatherContextStore.enabled(this) || weatherSamplePending) return
        val now = System.currentTimeMillis()
        val prefs = LocationTrackingStore.prefs(this)
        if (now - prefs.getLong("weather_last_sample_time", 0L) < WEATHER_SAMPLE_INTERVAL_MILLIS) return
        latestWeatherLocation = lastKnownWeatherLocation() ?: latestWeatherLocation
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        barometerRegistered = sensor?.let {
            sensorManager.registerListener(barometerListener, it, SensorManager.SENSOR_DELAY_NORMAL)
        } ?: false
        weatherSamplePending = true
        handler.removeCallbacks(stopBarometerSample)
        handler.removeCallbacks(finishWeatherSample)
        handler.postDelayed(stopBarometerSample, BAROMETER_SAMPLE_WINDOW_MILLIS)
        handler.postDelayed(finishWeatherSample, BAROMETER_SAMPLE_WINDOW_MILLIS)
    }

    private fun unregisterBarometer() {
        handler.removeCallbacks(stopBarometerSample)
        if (barometerRegistered) sensorManager.unregisterListener(barometerListener)
        barometerRegistered = false
    }

    private fun stopTracking() {
        weatherSamplePending = false
        handler.removeCallbacks(finishWeatherSample)
        unregisterBarometer()
        LocationTrackingStore
            .prefs(
                this,
            ).edit()
            .putBoolean("running", false)
            .putBoolean("workout_active", false)
            .apply()
        handler.removeCallbacks(hourlyCheck)
        runCatching { locationManager.removeUpdates(this) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onProviderDisabled(provider: String) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    @Deprecated("Deprecated in Android")
    override fun onStatusChanged(
        provider: String?,
        status: Int,
        extras: android.os.Bundle?,
    ) = Unit

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        weatherSamplePending = false
        handler.removeCallbacks(finishWeatherSample)
        unregisterBarometer()
        LocationTrackingStore
            .prefs(this)
            .edit()
            .putBoolean("running", false)
            .apply()
        handler.removeCallbacks(hourlyCheck)
        super.onDestroy()
    }
}
