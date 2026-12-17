package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.LocalTime

const val JAHIS_C07_VERSION = "JAHISTC07"
const val JAHIS_C08_VERSION = "JAHISTC08"

data class MedicationEntry(
    val id: String,
    val name: String,
    val amount: String?,
    val unit: String?,
    val directions: String?,
    val dispensedOn: String?,
    val pharmacy: String?,
    val useStatus: MedicationUseStatus = MedicationUseStatus.Unknown,
    val reminderPlan: MedicationReminderPlan? = null,
    val remindersPaused: Boolean = false,
    val recordType: MedicationRecordType = MedicationRecordType.Prescription,
    val useStartDate: String? = null,
    val useEndDate: String? = null,
    val recordedBy: String? = null,
    val productCode: String? = null,
    val doseEvents: List<MedicationDoseEvent> = emptyList(),
)

enum class MedicationUseStatus { Unknown, Current, Past }

enum class MedicationRecordType { Prescription, OverTheCounter }

enum class MedicationDoseStatus(
    val label: String,
) {
    Taken("Taken"),
    Skipped("Skipped"),
    Unconfirmed("Unconfirmed"),
}

data class MedicationDoseEvent(
    val date: String,
    val time: String,
    val status: MedicationDoseStatus,
)

data class HealthConnectMedicationSummary(
    val id: String,
    val name: String,
    val resourceType: String,
    val status: String?,
    val date: String?,
    val source: String,
)

data class MedicationReminderPlan(
    val startDate: String,
    val endDate: String,
    val times: List<String>,
)

fun createMedicationReminderPlan(
    startDate: String,
    endDate: String,
    times: String,
): MedicationReminderPlan {
    val start =
        runCatching { LocalDate.parse(startDate) }
            .getOrNull()
            ?.takeIf { it.toString() == startDate }
            ?: throw IllegalArgumentException("Enter the reminder start date as YYYY-MM-DD.")
    val end =
        runCatching { LocalDate.parse(endDate) }
            .getOrNull()
            ?.takeIf { it.toString() == endDate }
            ?: throw IllegalArgumentException("Enter the reminder end date as YYYY-MM-DD.")
    if (end.isBefore(start)) throw IllegalArgumentException("Reminder end date must not be before its start date.")
    val parsedTimes = times.split(',').map(String::trim)
    if (parsedTimes.isEmpty() ||
        parsedTimes.size > 8 ||
        parsedTimes.any { !it.matches(Regex("[0-2][0-9]:[0-5][0-9]")) }
    ) {
        throw IllegalArgumentException("Enter 1–8 daily times in HH:mm format, separated by commas.")
    }
    val uniqueTimes = parsedTimes.distinct()
    if (uniqueTimes.size != parsedTimes.size) throw IllegalArgumentException("Remove duplicate reminder times.")
    uniqueTimes.forEach { value ->
        if (runCatching {
                LocalTime.parse(value)
            }.isFailure
        ) {
            throw IllegalArgumentException("Enter valid daily times in 24-hour HH:mm format.")
        }
    }
    return MedicationReminderPlan(startDate, endDate, uniqueTimes.sorted())
}

fun medicationReminderWasNotifiedInTime(
    nowMillis: Long,
    triggerMillis: Long,
): Boolean = nowMillis >= triggerMillis && nowMillis - triggerMillis <= 24 * 60 * 60_000L

fun missedMedicationReminderOccurrences(
    entry: MedicationEntry,
    nowMillis: Long,
    zone: java.time.ZoneId,
): List<Pair<LocalDate, String>> {
    val today =
        java.time.Instant
            .ofEpochMilli(nowMillis)
            .atZone(zone)
            .toLocalDate()
    val plan = entry.reminderPlan ?: return emptyList()
    return listOf(today.minusDays(1), today).flatMap { date ->
        plan.times
            .filter { time ->
                medicationReminderEligible(entry, date) &&
                    medicationReminderWasNotifiedInTime(
                        nowMillis,
                        date
                            .atTime(LocalTime.parse(time))
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli(),
                    )
            }.map { date to it }
    }
}

fun medicationReminderEligible(
    entry: MedicationEntry,
    date: LocalDate,
): Boolean {
    val plan = entry.reminderPlan ?: return false
    if (entry.useStatus != MedicationUseStatus.Current || entry.remindersPaused) return false
    return date >= LocalDate.parse(plan.startDate) && date <= LocalDate.parse(plan.endDate)
}

fun medicationDoseStatus(
    entry: MedicationEntry,
    date: LocalDate,
    time: String,
): MedicationDoseStatus =
    entry.doseEvents.lastOrNull { it.date == date.toString() && it.time == time }?.status
        ?: MedicationDoseStatus.Unconfirmed

fun recordMedicationDoseStatus(
    entry: MedicationEntry,
    date: LocalDate,
    time: String,
    status: MedicationDoseStatus,
): MedicationEntry? {
    if (!time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) || runCatching { LocalTime.parse(time) }.isFailure) return null
    val dateKey = date.toString()
    val isScheduled =
        entry.reminderPlan?.let { plan ->
            runCatching {
                date >= LocalDate.parse(plan.startDate) && date <= LocalDate.parse(plan.endDate) && time in plan.times
            }.getOrDefault(false)
        } == true
    val isLogged = entry.doseEvents.any { it.date == dateKey && it.time == time }
    if (!isScheduled && !isLogged) return null

    val updated =
        entry.doseEvents.filterNot { it.date == dateKey && it.time == time } +
            MedicationDoseEvent(dateKey, time, status)
    return entry.copy(doseEvents = updated.sortedWith(compareBy(MedicationDoseEvent::date, MedicationDoseEvent::time)))
}

fun medicationEntriesNotAlreadySaved(
    existing: List<MedicationEntry>,
    imported: List<MedicationEntry>,
): List<MedicationEntry> {
    val knownIds = existing.mapTo(mutableSetOf()) { it.id }
    return imported.distinctBy { it.id }.filter { knownIds.add(it.id) }
}

sealed interface MedicationQrParseResult {
    data class Complete(
        val entries: List<MedicationEntry>,
    ) : MedicationQrParseResult

    data class NeedsMoreParts(
        val expected: Int?,
        val received: Int,
    ) : MedicationQrParseResult

    data class Invalid(
        val message: String,
    ) : MedicationQrParseResult
}

fun parseMedicationQrPayloads(payloads: List<String>): MedicationQrParseResult =
    try {
        if (payloads.isEmpty()) throw IllegalArgumentException("Scan a medication notebook QR code first.")
        if (payloads.sumOf(String::length) > 1_000_000) throw IllegalArgumentException("The scanned data is too large.")

        val firstLine =
            payloads
                .first()
                .lineSequence()
                .firstOrNull()
                ?.trim()
        val version = firstLine?.substringBefore(',')
        val orderedPayloads =
            if (version == JAHIS_C07_VERSION) {
                val joined = payloads.joinToString("")
                if (!joined.endsWith('\n')) return MedicationQrParseResult.NeedsMoreParts(null, payloads.size)
                listOf(joined)
            } else {
                payloads
            }
        val parts =
            orderedPayloads.map { payload ->
                val lines =
                    payload
                        .lineSequence()
                        .map(String::trim)
                        .filter(String::isNotEmpty)
                        .toList()
                val header =
                    lines.firstOrNull()?.split(',', limit = Int.MAX_VALUE)
                        ?: throw IllegalArgumentException("The QR code is empty.")
                if (header.firstOrNull() !in setOf(JAHIS_C07_VERSION, JAHIS_C08_VERSION)) {
                    throw IllegalArgumentException(
                        "Unsupported medication notebook format. This version supports JAHISTC07 and JAHISTC08.",
                    )
                }
                if (header.size != 2 || header[1] !in setOf("1", "2")) {
                    throw IllegalArgumentException("Invalid JAHIS output category.")
                }
                val category = header[1]
                val rows = lines.drop(1).map { line -> line.split(',', limit = Int.MAX_VALUE).map(String::trim) }
                val controls = rows.filter { it.firstOrNull() == "911" }
                if (controls.size >
                    1
                ) {
                    throw IllegalArgumentException("A QR part contains multiple split-control records.")
                }
                val control =
                    controls.singleOrNull()?.let { row ->
                        if (row.size != 4) throw IllegalArgumentException("Invalid JAHIS split-control record.")
                        val count = row[2].toIntOrNull()
                        val sequence = row[3].toIntOrNull()
                        if (row[1].length != 14 ||
                            !row[1].all { it in '0'..'9' } ||
                            count == null ||
                            count !in 1..999 ||
                            sequence == null ||
                            sequence !in 1..count
                        ) {
                            throw IllegalArgumentException("Invalid JAHIS split-control values.")
                        }
                        SplitControl(row[1], count, sequence)
                    }
                Part(rows.filterNot { it.firstOrNull() == "911" }, control, category)
            }

        val controls = parts.map { it.control }
        val orderedRows =
            if (controls.all { it == null }) {
                if (parts.size != 1) throw IllegalArgumentException("Import one complete QR dataset at a time.")
                parts.single().rows
            } else {
                val present = controls.filterNotNull()
                if (parts.map { it.category }.distinct().size != 1 ||
                    present.size != parts.size ||
                    present.map { it.id to it.count }.distinct().size != 1
                ) {
                    throw IllegalArgumentException("Scanned QR parts do not belong to the same JAHIS dataset.")
                }
                val count = present.first().count
                if (present.map { it.sequence }.distinct().size != present.size) {
                    throw IllegalArgumentException("This QR part was already scanned. Scan a different part.")
                }
                if (present.size != count) return MedicationQrParseResult.NeedsMoreParts(count, present.size)
                parts.sortedBy { it.control!!.sequence }.flatMap { it.rows }
            }

        MedicationQrParseResult.Complete(parseMedicationRecords(orderedRows))
    } catch (error: IllegalArgumentException) {
        MedicationQrParseResult.Invalid(error.message ?: "This medication notebook data is invalid.")
    }

private data class SplitControl(
    val id: String,
    val count: Int,
    val sequence: Int,
)

private data class Part(
    val rows: List<List<String>>,
    val control: SplitControl?,
    val category: String,
)

private data class PendingMedication(
    val rp: String,
    val name: String,
    val amount: String?,
    val unit: String?,
    val code: String?,
    val dispensedOn: String?,
    val pharmacy: String?,
    var directions: String? = null,
    val recordType: MedicationRecordType = MedicationRecordType.Prescription,
    val useStartDate: String? = null,
    val useEndDate: String? = null,
    val recordedBy: String? = null,
)

private fun parseMedicationRecords(rows: List<List<String>>): List<MedicationEntry> {
    val entries = mutableListOf<PendingMedication>()
    val directionsByRp = mutableMapOf<String, String>()
    var date: String? = null
    var pharmacy: String? = null

    rows.forEach { row ->
        when (row.firstOrNull()) {
            "5" -> {
                if (row.size < 3) throw IllegalArgumentException("A dispensing-date record is incomplete.")
                date = parseJahisDate(row.getOrNull(1).orEmpty())
                pharmacy = null
                directionsByRp.clear()
            }
            "11" -> pharmacy = row.getOrNull(1)?.takeIf(String::isNotBlank)
            "3" -> {
                if (row.size < 5 ||
                    row[1].isBlank()
                ) {
                    throw IllegalArgumentException("An OTC medicine record is incomplete.")
                }
                val recordedBy = row[4]
                if (recordedBy !in setOf("1", "2", "8", "9")) {
                    throw IllegalArgumentException("An OTC medicine record has an unsupported creator code.")
                }
                val start = row.getOrNull(2)?.takeIf(String::isNotBlank)?.let(::parseJahisDate)
                val end = row.getOrNull(3)?.takeIf(String::isNotBlank)?.let(::parseJahisDate)
                if (start != null && end != null && end < start) {
                    throw IllegalArgumentException("An OTC medicine end date is before its start date.")
                }
                entries +=
                    PendingMedication(
                        rp = row.getOrNull(5)?.takeIf(String::isNotBlank) ?: "otc-${entries.size}",
                        name = row[1],
                        amount = null,
                        unit = null,
                        code = row.getOrNull(6)?.takeIf(String::isNotBlank),
                        dispensedOn = null,
                        pharmacy = null,
                        recordType = MedicationRecordType.OverTheCounter,
                        useStartDate = start,
                        useEndDate = end,
                        recordedBy = recordedBy,
                    )
            }
            "201" -> {
                if (row.size < 8) throw IllegalArgumentException("A medicine record is incomplete.")
                val rp = row.getOrNull(1).orEmpty()
                val name = row.getOrNull(2).orEmpty()
                val dispensedOn = date ?: throw IllegalArgumentException("A medicine record has no dispensing date.")
                if (rp.isBlank() ||
                    name.isBlank()
                ) {
                    throw IllegalArgumentException("A medicine record is missing its prescription number or name.")
                }
                entries +=
                    PendingMedication(
                        rp,
                        name,
                        row.getOrNull(3)?.takeIf(String::isNotBlank),
                        row.getOrNull(4)?.takeIf(String::isNotBlank),
                        row.getOrNull(6)?.takeIf(String::isNotBlank),
                        dispensedOn,
                        pharmacy,
                        directionsByRp[rp],
                    )
            }
            "301" -> {
                if (row.size < 9) throw IllegalArgumentException("A medicine directions record is incomplete.")
                val rp = row.getOrNull(1).orEmpty()
                val directions = row.getOrNull(2)?.takeIf(String::isNotBlank)
                if (rp.isNotBlank() && directions != null) {
                    directionsByRp[rp] = directions
                    entries.filter { it.rp == rp && it.dispensedOn == date }.forEach { it.directions = directions }
                }
            }
        }
    }

    if (entries.isEmpty()) throw IllegalArgumentException("No supported medicine records were found in the QR data.")
    val occurrences = mutableMapOf<String, Int>()
    return entries.map { entry ->
        val idParts =
            if (entry.recordType == MedicationRecordType.Prescription) {
                listOf(
                    entry.dispensedOn.orEmpty(),
                    entry.pharmacy.orEmpty(),
                    entry.rp,
                    entry.name,
                    entry.amount.orEmpty(),
                    entry.unit.orEmpty(),
                    entry.code.orEmpty(),
                    entry.directions.orEmpty(),
                )
            } else {
                listOf(
                    entry.recordType.name,
                    entry.useStartDate.orEmpty(),
                    entry.useEndDate.orEmpty(),
                    entry.recordedBy.orEmpty(),
                    entry.rp,
                    entry.name,
                    entry.code.orEmpty(),
                )
            }
        val fingerprint = idParts.joinToString("") { "${it.length}:$it" }
        val occurrence = occurrences.getOrDefault(fingerprint, 0)
        occurrences[fingerprint] = occurrence + 1
        MedicationEntry(
            "$fingerprint|$occurrence",
            entry.name,
            entry.amount,
            entry.unit,
            entry.directions,
            entry.dispensedOn,
            entry.pharmacy,
            recordType = entry.recordType,
            useStartDate = entry.useStartDate,
            useEndDate = entry.useEndDate,
            recordedBy = entry.recordedBy,
            productCode = entry.code,
        )
    }
}

private fun parseJahisDate(value: String): String =
    try {
        when {
            value.length == 8 &&
                value.all {
                    it in '0'..'9'
                } ->
                LocalDate
                    .parse(
                        "${value.substring(0, 4)}-${value.substring(4, 6)}-${value.substring(6, 8)}",
                    ).toString()
            value.length == 7 -> {
                val (eraStart, nextEraStart) =
                    when (value[0]) {
                        'M' -> LocalDate.of(1868, 1, 25) to LocalDate.of(1912, 7, 30)
                        'T' -> LocalDate.of(1912, 7, 30) to LocalDate.of(1926, 12, 25)
                        'S' -> LocalDate.of(1926, 12, 25) to LocalDate.of(1989, 1, 8)
                        'H' -> LocalDate.of(1989, 1, 8) to LocalDate.of(2019, 5, 1)
                        'R' -> LocalDate.of(2019, 5, 1) to null
                        else -> throw IllegalArgumentException("Unsupported Japanese-era dispensing date.")
                    }
                val date =
                    LocalDate.of(
                        eraStart.year + value.substring(1, 3).toInt() - 1,
                        value.substring(3, 5).toInt(),
                        value.substring(5, 7).toInt(),
                    )
                if (date < eraStart || (nextEraStart != null && date >= nextEraStart)) {
                    throw IllegalArgumentException("Invalid Japanese-era dispensing date.")
                }
                date.toString()
            }
            else -> throw IllegalArgumentException("Unsupported dispensing date format.")
        }
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Invalid dispensing date in JAHIS data.", error)
    }
