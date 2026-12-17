package com.github.typingtanuki.healthdroido

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class HealthHistoryCache(
    context: Context,
) : SQLiteOpenHelper(context, "health_history.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE days (date TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)")
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) = Unit

    fun prune(today: LocalDate) {
        writableDatabase.delete(
            "days",
            "date < ? OR date > ?",
            arrayOf(today.minusDays(364).toString(), today.toString()),
        )
    }

    fun replace(
        days: List<JournalDay>,
        today: LocalDate,
        titles: Set<String>,
    ) {
        val oldest = today.minusDays(364)
        writableDatabase.beginTransaction()
        try {
            days.filter { it.date >= oldest && !it.date.isAfter(today) }.forEach { day ->
                val merged = mergeCachedJournalDay(read(day.date, day.date).firstOrNull(), day, titles)
                writableDatabase.execSQL(
                    "INSERT OR REPLACE INTO days(date, payload) VALUES(?, ?)",
                    arrayOf(day.date.toString(), encode(merged)),
                )
            }
            writableDatabase.delete("days", "date < ? OR date > ?", arrayOf(oldest.toString(), today.toString()))
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    fun read(
        start: LocalDate,
        endInclusive: LocalDate,
    ): List<JournalDay> =
        readableDatabase
            .rawQuery(
                "SELECT payload FROM days WHERE date >= ? AND date <= ? ORDER BY date DESC",
                arrayOf(start.toString(), endInclusive.toString()),
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) runCatching { add(decode(cursor.getString(0))) } }
            }

    private fun encode(day: JournalDay) =
        JSONObject()
            .put("date", day.date.toString())
            .put("sleepMinutes", day.sleepMinutes ?: JSONObject.NULL)
            .put(
                "workoutMetrics",
                JSONArray().apply {
                    day.workoutMetrics.forEach { metric ->
                        put(
                            JSONObject()
                                .put(
                                    "activity",
                                    metric.activity,
                                ).put("source", metric.source)
                                .put("metric", metric.metric)
                                .put(
                                    "date",
                                    metric.date.toString(),
                                ).put("sessionStartMillis", metric.sessionStartMillis)
                                .put("value", metric.value)
                                .put("sessionDurationMinutes", metric.sessionDurationMinutes ?: JSONObject.NULL)
                                .put("sampleCount", metric.sampleCount ?: JSONObject.NULL),
                        )
                    }
                },
            ).put(
                "bodyMetrics",
                JSONArray().apply {
                    day.bodyMetrics.forEach { metric ->
                        put(
                            JSONObject()
                                .put("title", metric.title)
                                .put("timeMillis", metric.timeMillis)
                                .put("value", metric.value)
                                .put("source", metric.source),
                        )
                    }
                },
            ).put(
                "vitalMetrics",
                JSONArray().apply {
                    day.vitalMetrics.forEach { metric ->
                        put(
                            JSONObject()
                                .put("title", metric.title)
                                .put("unit", metric.unit)
                                .put("sampleCount", metric.sampleCount)
                                .put(
                                    "summary",
                                    JSONObject()
                                        .put("minimum", metric.summary.minimum)
                                        .put("average", metric.summary.average)
                                        .put("maximum", metric.summary.maximum),
                                ).put(
                                    "source",
                                    JSONObject()
                                        .put("packageName", metric.source.packageName ?: JSONObject.NULL)
                                        .put("deviceType", metric.source.deviceType ?: JSONObject.NULL)
                                        .put("deviceManufacturer", metric.source.deviceManufacturer ?: JSONObject.NULL)
                                        .put("deviceModel", metric.source.deviceModel ?: JSONObject.NULL)
                                        .put("recordingMethod", metric.source.recordingMethod ?: JSONObject.NULL)
                                        .put("measurementSite", metric.source.measurementSite ?: JSONObject.NULL),
                                ),
                        )
                    }
                },
            ).put(
                "lines",
                JSONArray().apply {
                    day.lines.filter { it.medicationDose == null }.forEach { line ->
                        put(
                            JSONObject()
                                .put("text", line.text)
                                .put("category", line.category?.name ?: JSONObject.NULL)
                                .put("widgetTitle", line.widgetTitle ?: JSONObject.NULL)
                                .put(
                                    "sparkline",
                                    JSONArray().apply {
                                        line.sparkline.forEach { point ->
                                            put(
                                                point?.let {
                                                    JSONObject()
                                                        .put(
                                                            "min",
                                                            it.minimum,
                                                        ).put("avg", it.average)
                                                        .put("max", it.maximum)
                                                }
                                                    ?: JSONObject.NULL,
                                            )
                                        }
                                    },
                                ),
                        )
                    }
                },
            ).toString()

    private fun decode(payload: String): JournalDay {
        val json = JSONObject(payload)
        val lines =
            json.getJSONArray("lines").let { array ->
                (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    val sparkline =
                        item.getJSONArray("sparkline").let { points ->
                            (0 until points.length()).map { pointIndex ->
                                if (points.isNull(pointIndex)) {
                                    null
                                } else {
                                    points.getJSONObject(pointIndex).let {
                                        JournalSparklinePoint(
                                            it.getDouble("min"),
                                            it.getDouble("avg"),
                                            it.getDouble("max"),
                                        )
                                    }
                                }
                            }
                        }
                    JournalLine(
                        item.getString("text"),
                        item
                            .optString(
                                "category",
                            ).takeIf { !item.isNull("category") && it.isNotEmpty() }
                            ?.let(HealthCategory::valueOf),
                        item.optString("widgetTitle").takeIf { !item.isNull("widgetTitle") && it.isNotEmpty() },
                        sparkline,
                    )
                }
            }
        val workoutMetrics =
            json
                .optJSONArray("workoutMetrics")
                ?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        runCatching {
                            array.getJSONObject(index).let { metric ->
                                WorkoutMetricObservation(
                                    metric.getString("activity"),
                                    metric.getString("source"),
                                    metric.getString("metric"),
                                    LocalDate.parse(metric.getString("date")),
                                    metric.getLong("sessionStartMillis"),
                                    metric.getDouble("value"),
                                    metric
                                        .optLong(
                                            "sessionDurationMinutes",
                                        ).takeIf { !metric.isNull("sessionDurationMinutes") },
                                    metric.optInt("sampleCount").takeIf { !metric.isNull("sampleCount") && it > 0 },
                                )
                            }
                        }.getOrNull()
                    }
                }.orEmpty()
        val bodyMetrics =
            json
                .optJSONArray("bodyMetrics")
                ?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        runCatching {
                            array.getJSONObject(index).let { metric ->
                                BodyMetricObservation(
                                    metric.getString("title"),
                                    metric.getLong("timeMillis"),
                                    metric.getDouble("value"),
                                    metric.getString("source"),
                                )
                            }
                        }.getOrNull()
                    }
                }.orEmpty()
        val vitalMetrics =
            json
                .optJSONArray("vitalMetrics")
                ?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        runCatching {
                            array.getJSONObject(index).let { metric ->
                                val source = metric.getJSONObject("source")

                                fun optionalString(key: String) =
                                    source.optString(key).takeUnless {
                                        source.isNull(key) ||
                                            it.isBlank()
                                    }

                                fun optionalInt(key: String) = source.optInt(key).takeUnless { source.isNull(key) }
                                val summary = metric.getJSONObject("summary")
                                JournalVitalSummary(
                                    metric.getString("title"),
                                    metric.getString("unit"),
                                    HealthMeasurementSource(
                                        optionalString("packageName"),
                                        optionalInt("deviceType"),
                                        optionalString("deviceManufacturer"),
                                        optionalString("deviceModel"),
                                        optionalInt("recordingMethod"),
                                        optionalString("measurementSite"),
                                    ),
                                    JournalMetricSummary(
                                        summary.getDouble("minimum"),
                                        summary.getDouble("average"),
                                        summary.getDouble("maximum"),
                                    ),
                                    metric.getInt("sampleCount"),
                                )
                            }
                        }.getOrNull()
                    }
                }.orEmpty()
        return JournalDay(
            LocalDate.parse(json.getString("date")),
            lines,
            json.optLong("sleepMinutes").takeIf { !json.isNull("sleepMinutes") },
            workoutMetrics,
            bodyMetrics,
            vitalMetrics,
        )
    }
}
