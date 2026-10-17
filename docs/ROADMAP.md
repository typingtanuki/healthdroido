# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities favor useful connections between existing data, clear treatment of missing data, and privacy over adding metrics for their own sake.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals (including daily RMSSD HRV trends), and body measurements, with derived summaries, paginated reads, optional older-history access, selectable trends, sleep stages, recent workout sessions, optional intensity minutes, and a locally stored step target.
- Direct-record cards show source and last-modified time when available. Record-based HRV, oxygen-saturation, and respiratory-rate histories show source by interval; Health Connect aggregate histories disclose when per-interval attribution is unavailable.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows screen time and notification summaries with optional system access; opt-in music listening uses active media metadata and keeps daily duration/creator totals locally.
- Android Settings separates Permissions, Targets, Widgets, and Tracking; Permissions contains location-based activity/weather opt-ins, while Tracking contains workout controls.
- Optional Android location tracking heuristically detects activities. Opt-in hourly Open-Meteo weather context and device barometer pressure can be associated with detections. Tracking data can be reviewed and cleared locally.
- The Movement tab shows local activities separately from Health Connect workout sessions, with record source visible and no cross-source deduplication assumed.
- Android's Morning overview summarizes the latest recorded sleep session, latest available readings, and current weather when collection is enabled.
- The Android-only Journal shows one local week of available readings, sleep, weather, activity sessions, and scheduled medication reminders in flat daily cards, with full-day hourly metric sparklines and details opening in place.
- A conditional first Review tab surfaces well-covered personal sleep and HRV changes, with links to supporting widgets and no composite score.
- Android's お薬手帳 tab imports local JAHIS 2.6 prescription and OTC history, lets users explicitly mark records current or past, and supports opt-in reminders from user-entered schedules; memo-only payloads and real-world scanner compatibility remain under evaluation.

## Prioritized improvements

Items are listed alphabetically and linked to implementation task briefs. They are proposals, not scheduled work.

- [Blood pressure and glucose history](tasks/vital-history-blood-pressure-glucose.md): add dated views of existing Health Connect records.
- [Compare health reading sources](tasks/source-comparison.md): review contemporaneous values side by side without merging sources.
- [Daily context log for health trends](tasks/daily-context-log.md): optionally record dated personal context for reviewing existing trends.
- [Dose logging for medication reminders](tasks/dose-logging.md): explicitly record scheduled doses without inferring from reminders.
- [Japanese medication notebook import and tracking](tasks/japanese-medication-notebook.md): validate real-world QR compatibility; Health Connect FHIR sync is deferred pending a concrete use case.
- [Monitor enabled and audible alarms](tasks/enabled-alarm-monitoring.md): first verify which alarm details Android exposes reliably.
- [Night overview](tasks/night-overview.md): summarize today's activity and available current readings without a composite score.
- [Screen-time and sleep comparison](tasks/screen-time-sleep-comparison.md): show an optional, coverage-aware descriptive comparison.

## Recently completed

- [Activity detail modal](tasks/activity-detail-modal.md)
- [Activity detection performance](tasks/activity-detection-performance.md)
- [Android lifecycle regression tests](tasks/android-lifecycle-regression-tests.md)
- [Exclude wellness history from backup](tasks/exclude-wellness-history-from-backup.md)
- [Health journal timeline](tasks/health-journal-timeline.md)
- [Journal metric sparklines](tasks/journal-metric-sparklines.md)
- [Journal value details](tasks/journal-value-navigation.md)
- [Local data corruption recovery](tasks/local-data-corruption-recovery.md)
- [Medication page-token guard](tasks/medication-page-token-guard.md)
- [Missed medication reminders](tasks/missed-medication-reminders.md)
- [Morning overview](tasks/morning-overview.md)
- [Recover missed reminders after reboot](tasks/recover-missed-reminders-after-reboot.md)
- [Reject stale weather samples after setting changes](tasks/weather-opt-out-generation.md)
- [Review activity detection](tasks/review-activity-detection.md)
- [Settings permission consolidation](tasks/settings-permission-consolidation.md)
- [Settings tab swipe navigation](tasks/settings-tab-swipe-navigation.md)
- [Tracking service state](tasks/tracking-service-state.md)

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
- Show time windows, units, source, and sample coverage for derived comparisons; distinguish missing data from measured zero.
- Do not infer causation from observational correlations or combine unlike measures into an opaque readiness score.
