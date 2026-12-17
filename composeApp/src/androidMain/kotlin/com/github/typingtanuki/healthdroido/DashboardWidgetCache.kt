package com.github.typingtanuki.healthdroido

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

data class CachedDashboard(
    val widgets: Map<HealthCategory, List<HealthWidget>>,
    val sleepDays: List<SleepDay>,
    val historyDays: Int = 14,
)

object DashboardWidgetCache {
    private const val PREFERENCES = "dashboard_cache"
    private const val KEY_SNAPSHOT = "snapshot"
    private const val VERSION = 1
    private val categories =
        setOf(HealthCategory.Activity, HealthCategory.Sleep, HealthCategory.Vitals, HealthCategory.Body)

    fun read(context: Context): CachedDashboard {
        val encoded =
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_SNAPSHOT, null)
                ?: return CachedDashboard(emptyMap(), emptyList())
        return decodeSnapshot(encoded)
    }

    fun write(
        context: Context,
        widgets: Map<HealthCategory, List<HealthWidget>>,
        sleepDays: List<SleepDay>,
        historyDays: Int,
    ) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val encoded = encodeSnapshot(widgets, sleepDays, historyDays)
        preferences
            .edit()
            .apply {
                if (encoded == null) remove(KEY_SNAPSHOT) else putString(KEY_SNAPSHOT, encoded)
            }.apply()
    }

    fun encodeSnapshot(
        widgets: Map<HealthCategory, List<HealthWidget>>,
        sleepDays: List<SleepDay>,
        historyDays: Int,
    ): String? =
        runCatching {
            val storedWidgets = JSONObject()
            categories.forEach { category ->
                widgets[category]?.let { entries ->
                    storedWidgets.put(category.name, JSONArray().apply { entries.forEach { put(it.toJson()) } })
                }
            }
            JSONObject()
                .put("version", VERSION)
                .put("widgets", storedWidgets)
                .put("sleepDays", JSONArray().apply { sleepDays.forEach { put(it.toJson()) } })
                .put("historyDays", historyDays)
                .toString()
        }.getOrNull()

    fun decodeSnapshot(encoded: String): CachedDashboard =
        runCatching {
            val root = JSONObject(encoded)
            require(root.optInt("version") == VERSION)
            val storedWidgets = root.optJSONObject("widgets") ?: JSONObject()
            val widgets =
                categories
                    .mapNotNull { category ->
                        val entries = storedWidgets.optJSONArray(category.name).decode(::decodeWidget)
                        category.takeIf { entries.isNotEmpty() }?.let { it to entries }
                    }.toMap()
            CachedDashboard(
                widgets,
                root.optJSONArray("sleepDays").decode(::decodeSleepDay),
                root.optInt("historyDays", 14).takeIf { it in setOf(7, 14, 30) } ?: 14,
            )
        }.getOrDefault(CachedDashboard(emptyMap(), emptyList()))

    private fun <T> JSONArray?.decode(decode: (JSONObject) -> T): List<T> =
        this
            ?.let { array ->
                (0 until array.length()).mapNotNull { index ->
                    runCatching { decode(array.getJSONObject(index)) }.getOrNull()
                }
            }.orEmpty()

    private fun HealthWidget.toJson() =
        JSONObject()
            .put("title", title)
            .putNullable("value", value)
            .putNullable("supportingText", supportingText)
            .put("hasPermission", hasPermission)
            .put("history", JSONArray().apply { history.forEach { put(it.toJson()) } })
            .putNullable("historyLabel", historyLabel)
            .putNullable("source", source)
            .putNullable("updatedAt", updatedAt)
            .put("sourceComparisons", JSONArray().apply { sourceComparisons.forEach { put(it.toJson()) } })
            .putNullable("goalText", goalText)
            .put("barItems", JSONArray().apply { barItems.forEach { put(it.toJson()) } })
            .put("hasData", hasData)
            .putNullable("historyTarget", historyTarget)
            .put("scaleHistoryToDataRange", scaleHistoryToDataRange)
            .putNullable("atAGlanceText", atAGlanceText)
            .putNullable("weightTrend", weightTrend?.toJson())
            .put("historySourcesAvailable", historySourcesAvailable)
            .put("historySourceAttributionRelevant", historySourceAttributionRelevant)
            .putNullable("reviewNote", reviewNote)
            .putNullable(
                "vitalHistory",
                vitalHistory?.let { days ->
                    JSONArray().apply { days.forEach { put(it.toJson()) } }
                },
            ).putNullable("meter", meter?.toJson())
            .putNullable("comparisonSummary", comparisonSummary)
            .putNullable("comparisonCoverage", comparisonCoverage)

    private fun decodeWidget(json: JSONObject) =
        HealthWidget(
            title = json.getString("title"),
            value = json.nullableString("value"),
            supportingText = json.nullableString("supportingText"),
            hasPermission = json.optBoolean("hasPermission"),
            history = json.optJSONArray("history").decode(::decodeHistoryBar),
            historyLabel = json.nullableString("historyLabel"),
            source = json.nullableString("source"),
            updatedAt = json.nullableString("updatedAt"),
            sourceComparisons = json.optJSONArray("sourceComparisons").decode(::decodeSourceReading),
            goalText = json.nullableString("goalText"),
            barItems = json.optJSONArray("barItems").decode(::decodeBarItem),
            hasData = json.optBoolean("hasData", json.nullableString("value") != null),
            historyTarget = json.nullableFloat("historyTarget"),
            scaleHistoryToDataRange = json.optBoolean("scaleHistoryToDataRange"),
            atAGlanceText = json.nullableString("atAGlanceText"),
            weightTrend = json.optJSONObject("weightTrend")?.let(::decodeWeightTrend),
            historySourcesAvailable = json.optBoolean("historySourcesAvailable"),
            historySourceAttributionRelevant = json.optBoolean("historySourceAttributionRelevant"),
            reviewNote = json.nullableString("reviewNote"),
            vitalHistory =
                if (json.isNull(
                        "vitalHistory",
                    )
                ) {
                    null
                } else {
                    json.optJSONArray("vitalHistory").decode(::decodeVitalDay)
                },
            comparisonSummary = json.nullableString("comparisonSummary"),
            comparisonCoverage = json.nullableString("comparisonCoverage"),
            meter =
                if (json.getString("title") in setOf("Oxygen saturation", "Last sleep")) {
                    null
                } else {
                    json.optJSONObject("meter")?.let(::decodeWidgetMeter)
                },
        )

    private fun HealthWidgetMeter.toJson() =
        JSONObject()
            .put("style", style.name)
            .put("segments", JSONArray().apply { segments.forEach { put(it.toJson()) } })
            .putNullable("centerText", centerText)
            .putNullable("averageMarkerFraction", averageMarkerFraction)
            .putNullable("averageMarkerLabel", averageMarkerLabel)

    private fun HealthWidgetMeterSegment.toJson() =
        JSONObject()
            .put("fraction", fraction.toDouble())
            .put("color", color.name)

    private fun decodeWidgetMeter(json: JSONObject) =
        runCatching {
            HealthWidgetMeter(
                style = HealthWidgetMeterStyle.valueOf(json.getString("style")),
                segments =
                    json
                        .optJSONArray("segments")
                        .decode(::decodeMeterSegment)
                        .ifEmpty { json.optJSONArray("tracks").decode(::decodeLegacyMeterTrack) },
                centerText = json.nullableString("centerText"),
                averageMarkerFraction = json.nullableFloat("averageMarkerFraction"),
                averageMarkerLabel = json.nullableString("averageMarkerLabel"),
            )
        }.getOrNull()

    private fun decodeMeterSegment(json: JSONObject) =
        HealthWidgetMeterSegment(
            fraction = json.getDouble("fraction").toFloat(),
            color = HealthWidgetMeterColor.valueOf(json.getString("color")),
        )

    private fun decodeLegacyMeterTrack(json: JSONObject) =
        HealthWidgetMeterSegment(
            fraction = json.getDouble("fraction").toFloat(),
            color = HealthWidgetMeterColor.valueOf(json.getString("color")),
        )

    private fun HistoryBar.toJson() =
        JSONObject()
            .put("min", min.toDouble())
            .put("max", max.toDouble())
            .put("average", average.toDouble())
            .put("hasValue", hasValue)
            .putNullable("label", label)
            .putNullable("sourceSummary", sourceSummary)

    private fun decodeHistoryBar(json: JSONObject) =
        HistoryBar(
            min = json.getDouble("min").toFloat(),
            max = json.getDouble("max").toFloat(),
            hasValue = json.optBoolean("hasValue", true),
            average = json.optDouble("average", json.optDouble("max")).toFloat(),
            label = json.nullableString("label"),
            sourceSummary = json.nullableString("sourceSummary"),
        )

    private fun HealthSourceReading.toJson() =
        JSONObject()
            .put(
                "sourceId",
                sourceId,
            ).put("sourceLabel", sourceLabel)
            .put("measuredAt", measuredAt.toString())
            .put("value", value)
            .putNullable("conversionNote", conversionNote)
            .putNullable("timestampLabel", timestampLabel)

    private fun decodeSourceReading(json: JSONObject) =
        HealthSourceReading(
            sourceId = json.getString("sourceId"),
            sourceLabel = json.getString("sourceLabel"),
            measuredAt = Instant.parse(json.getString("measuredAt")),
            value = json.getString("value"),
            conversionNote = json.nullableString("conversionNote"),
            timestampLabel = json.nullableString("timestampLabel"),
        )

    private fun WellnessBarItem.toJson() =
        JSONObject().put("label", label).put("detail", detail).put("fraction", fraction.toDouble())

    private fun decodeBarItem(json: JSONObject) =
        WellnessBarItem(json.getString("label"), json.getString("detail"), json.getDouble("fraction").toFloat())

    private fun WeightTrend.toJson() =
        JSONObject()
            .put("startMillis", startMillis)
            .put("endMillis", endMillis)
            .put("points", JSONArray().apply { points.forEach { put(it.toJson()) } })
            .put("rollingMedians", JSONArray().apply { rollingMedians.forEach { put(it.toJson()) } })

    private fun decodeWeightTrend(json: JSONObject) =
        WeightTrend(
            json.getLong("startMillis"),
            json.getLong("endMillis"),
            json.optJSONArray("points").decode(::decodeWeightPoint),
            json.optJSONArray("rollingMedians").decode(::decodeWeightMedian),
        )

    private fun WeightTrendPoint.toJson() =
        JSONObject()
            .put("timeMillis", timeMillis)
            .put("kilograms", kilograms)
            .putNullable("source", source)
            .putNullable("sourceIdentity", sourceIdentity)

    private fun decodeWeightPoint(json: JSONObject): WeightTrendPoint {
        val source = json.nullableString("source")
        return WeightTrendPoint(
            json.getLong("timeMillis"),
            json.getDouble("kilograms"),
            source,
            json.nullableString("sourceIdentity") ?: source,
        )
    }

    private fun WeightTrendMedianPoint.toJson() =
        JSONObject()
            .put("timeMillis", timeMillis)
            .put("kilograms", kilograms)
            .put("sourceIdentity", sourceIdentity)
            .putNullable("source", source)

    private fun decodeWeightMedian(json: JSONObject) =
        WeightTrendMedianPoint(
            json.getLong("timeMillis"),
            json.getDouble("kilograms"),
            json.getString("sourceIdentity"),
            json.nullableString("source"),
        )

    private fun VitalMeasurementDay.toJson() =
        JSONObject()
            .put("date", date.toString())
            .put("measurements", JSONArray().apply { measurements.forEach { put(it.toJson()) } })

    private fun decodeVitalDay(json: JSONObject) =
        VitalMeasurementDay(
            LocalDate.parse(json.getString("date")),
            json.optJSONArray("measurements").decode(::decodeMeasurement),
        )

    private fun VitalMeasurement.toJson() =
        JSONObject()
            .put("measuredAt", measuredAt.toString())
            .put("value", value)
            .put("source", source)

    private fun decodeMeasurement(json: JSONObject) =
        VitalMeasurement(
            Instant.parse(json.getString("measuredAt")),
            json.getString("value"),
            json.getString("source"),
        )

    private fun SleepDay.toJson() =
        JSONObject().put("label", label).put("hours", hours.toDouble()).put("hasRecord", hasRecord)

    private fun decodeSleepDay(json: JSONObject) =
        SleepDay(json.getString("label"), json.getDouble("hours").toFloat(), json.getBoolean("hasRecord"))

    private fun JSONObject.putNullable(
        key: String,
        value: String?,
    ): JSONObject = put(key, value ?: JSONObject.NULL)

    private fun JSONObject.putNullable(
        key: String,
        value: Float?,
    ): JSONObject =
        put(
            key,
            value?.toDouble() ?: JSONObject.NULL,
        )

    private fun JSONObject.putNullable(
        key: String,
        value: JSONObject?,
    ): JSONObject = put(key, value ?: JSONObject.NULL)

    private fun JSONObject.putNullable(
        key: String,
        value: JSONArray?,
    ): JSONObject = put(key, value ?: JSONObject.NULL)

    private fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else optString(key)

    private fun JSONObject.nullableFloat(key: String): Float? = if (isNull(key)) null else optDouble(key).toFloat()
}
