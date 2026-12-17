package com.github.typingtanuki.healthdroido

import android.content.Context
import android.util.Base64
import java.time.LocalDate
import java.time.ZoneId

private const val MUSIC_PREFS = "music_listening"
private const val ENABLED_KEY = "tracking_enabled"
private const val TOTAL_PREFIX = "total|"
private const val CREATOR_PREFIX = "creator|"
private const val NAME_PREFIX = "creator_name|"

data class MusicCreatorDuration(
    val creator: MusicCreator,
    val durationMillis: Long,
)

data class MusicListeningTotals(
    val totalMillis: Long,
    val creators: List<MusicCreatorDuration>,
) {
    val attributedMillis: Long get() = creators.sumOf { it.durationMillis }
}

object MusicListeningStore {
    fun isEnabled(context: Context): Boolean = preferences(context).getBoolean(ENABLED_KEY, false)

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) = WellnessNotificationListener.setMusicTrackingEnabled(context, enabled)

    internal fun persistEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        preferences(context).edit().putBoolean(ENABLED_KEY, enabled).apply()
    }

    fun today(context: Context): MusicListeningTotals {
        val today = LocalDate.now(ZoneId.systemDefault())
        val prefs = preferences(context)
        prune(prefs, today)
        val date = today.toString()
        val creators =
            prefs.all.keys
                .asSequence()
                .filter { it.startsWith("$CREATOR_PREFIX$date|") }
                .mapNotNull { key ->
                    val id = decode(key.substringAfterLast('|')) ?: return@mapNotNull null
                    val duration = prefs.getLong(key, 0L)
                    val name = prefs.getString("$NAME_PREFIX$date|${encode(id)}", null) ?: return@mapNotNull null
                    MusicCreatorDuration(MusicCreator(id, name), duration)
                }.filter { it.durationMillis > 0 }
                .associateBy { it.creator.id }
                .toMutableMap()
        var total = prefs.getLong(TOTAL_PREFIX + date, 0L)
        val now = System.currentTimeMillis()
        WellnessNotificationListener.currentMusicSlice()?.let { live ->
            val start =
                maxOf(live.startEpochMillis, today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
            val duration = minOf(live.endEpochMillis, now) - start
            if (duration > 0) {
                total += duration
                live.creator?.let { creator ->
                    val existing = creators[creator.id]?.durationMillis ?: 0L
                    creators[creator.id] = MusicCreatorDuration(creator, existing + duration)
                }
            }
        }
        return MusicListeningTotals(total, creators.values.sortedByDescending { it.durationMillis })
    }

    fun record(
        context: Context,
        slice: MusicListeningSlice,
    ) {
        if (!isEnabled(context) || slice.endEpochMillis <= slice.startEpochMillis) return
        val prefs = preferences(context)
        val zone = ZoneId.systemDefault()
        val editor = prefs.edit()
        splitMusicListeningSlice(slice, zone).forEach { dailySlice ->
            val date = dailySlice.date.toString()
            val duration = dailySlice.durationMillis
            val totalKey = TOTAL_PREFIX + date
            editor.putLong(totalKey, prefs.getLong(totalKey, 0L) + duration)
            slice.creator?.let { creator ->
                val encodedId = encode(creator.id)
                val creatorKey = "$CREATOR_PREFIX$date|$encodedId"
                val nameKey = "$NAME_PREFIX$date|$encodedId"
                editor.putLong(creatorKey, prefs.getLong(creatorKey, 0L) + duration)
                editor.putString(nameKey, creator.name)
            }
        }
        staleKeys(prefs, LocalDate.now(zone)).forEach(editor::remove)
        editor.apply()
    }

    fun clear(context: Context) {
        val prefs = preferences(context)
        prefs
            .edit()
            .also { editor ->
                prefs.all.keys
                    .filterNot { it == ENABLED_KEY }
                    .forEach(editor::remove)
            }.apply()
    }

    private fun preferences(context: Context) = context.getSharedPreferences(MUSIC_PREFS, Context.MODE_PRIVATE)

    private fun prune(
        prefs: android.content.SharedPreferences,
        today: LocalDate,
    ) {
        val staleKeys = staleKeys(prefs, today)
        if (staleKeys.isNotEmpty()) prefs.edit().also { editor -> staleKeys.forEach(editor::remove) }.apply()
    }

    private fun staleKeys(
        prefs: android.content.SharedPreferences,
        today: LocalDate,
    ): List<String> {
        val firstKeptDate = today.minusDays(29)
        return prefs.all.keys.filter { key ->
            val date =
                when {
                    key.startsWith(TOTAL_PREFIX) -> key.removePrefix(TOTAL_PREFIX)
                    key.startsWith(
                        CREATOR_PREFIX,
                    ) ||
                        key.startsWith(NAME_PREFIX) -> key.substringAfter('|').substringBefore('|')
                    else -> null
                }
            date?.let { runCatching { LocalDate.parse(it).isBefore(firstKeptDate) }.getOrDefault(true) } ?: false
        }
    }

    private fun encode(value: String) =
        Base64.encodeToString(
            value.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )

    private fun decode(value: String) =
        runCatching {
            String(
                Base64.decode(
                    value,
                    Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
                ),
                Charsets.UTF_8,
            )
        }.getOrNull()
}
