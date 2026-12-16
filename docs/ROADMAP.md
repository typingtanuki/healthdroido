# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities favor useful connections between existing data, clear treatment of missing data, and privacy over adding metrics for their own sake.

## Current capabilities

- Android uses five bottom-navigation destinations—Overview, Activity, Sleep, Vitals, and More. Overview switches between Morning and Tonight. More groups Journal/medication records, Body/Wellness/Weather, and Review/Settings; unpinned primary pages remain reachable under Dashboard pages. Activity has separate Metrics and Workouts & activities views, keeping local/manual activities distinct from Health Connect sessions. Exploratory cross-metric comparisons live under More → Exploratory Comparisons, with descriptive summaries and coverage on cards and method/source details on demand. Vitals are grouped into Overnight & Autonomic, Cardiorespiratory, and Episodic & Targeted Measurements; no-data episodic cards are collapsed under Available Vitals. Body separates active trends from a source-attributed Body snapshot.
- Health Connect dashboard for activity, sleep, vitals (including daily RMSSD HRV and 30/90-day VO₂ max trends), and body measurements, with derived summaries, paginated reads, optional older-history access, selectable trends, sleep stages, recent workout sessions, optional intensity minutes, and a locally stored step target. Body fat and lean mass now have 90-day cached history charts.
- Direct-record cards show source and last-modified time when available, and detail views compare nearby same-type readings across sources without merging them. Record-based HRV, oxygen-saturation, and respiratory-rate histories show source by interval; Health Connect aggregate histories disclose when per-interval attribution is unavailable.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows screen time and notification summaries with optional system access; an optional local comparison pairs screen time and sleep when coverage permits. Optional Health Connect access adds source-separated logged hydration, nutrition, and mindfulness summaries without caching them in the app. Opt-in music listening uses active media metadata and keeps daily duration/creator totals locally.
- Android Settings separates Permissions, Targets, Widgets, and Tracking; Permissions contains location-based activity/weather opt-ins, while Tracking contains workout controls.
- Optional Android location tracking heuristically detects activities. Opt-in hourly Open-Meteo weather context and device barometer pressure can be associated with detections. Tracking data can be reviewed and cleared locally.
- Activity includes a **Workouts & activities** view that shows on-device/manual activities separately from Health Connect workouts, with source visible and no cross-source deduplication assumed.
- Android Morning and Tonight overview pages summarize existing sleep, hourly readings, weather, activity, workouts, and Wellness data without a composite body-state score. Tonight also shows the time until Android's next reported alarm-clock event without predicting sleep or alarm audibility.
- The Android-only Journal shows one local week of available readings, sleep, weather, activity sessions, scheduled medication reminders with user-recorded dose statuses, and optional editable daily context in flat cards, with full-day hourly metric sparklines and details opening in place. Each date card places the daily check-in and medication controls before the read-only recorded-day summary. A private one-year SQLite cache retains supported daily Health Connect metrics and comparison inputs; Sleep compares cached sleep with explicit context answers and on-demand next-morning HRV/resting-heart-rate or workout-day records when coverage permits; Activity compares cached power, speed, and cycling/running cadence within same-type, same-source workouts.
- Settings → Permissions groups Health Connect, device/app access, and insights/alerts by capability, exposes older-history status, and distinguishes provider, permission, history-limited, and no-record states; Linux desktop shows Health Connect as Android-only without permission actions.
- A conditional Review page under More surfaces well-covered personal sleep and HRV changes, with links to supporting widgets and no composite score.
- Android's お薬手帳 tab imports local JAHIS 2.4–2.6 prescription and OTC history, lets users explicitly mark records current or past, supports opt-in reminders from user-entered schedules and user-recorded dose statuses, and offers read-only Health Connect Medical Records summaries; memo-only payloads and real-world scanner compatibility remain under evaluation.

## Prioritized improvements

Remaining roadmap work is tracked in Beads issues rather than this document. Run `bd ready` to find available work or `bd list --status=open` to see all open tasks. Issues link to their supporting briefs or investigations. The [health metrics and wellness insights investigation](investigations/health-metrics-and-insights.md#delivery) explains the priorities and evidence behind epic `health-6x9`.

## Recently completed

- [Activity detail modal](tasks/activity-detail-modal.md)
- [Activity detection performance](tasks/activity-detection-performance.md)
- [Android lifecycle regression tests](tasks/android-lifecycle-regression-tests.md)
- [Body-composition trends](tasks/body-composition-trends.md)
- [Compare health reading sources](tasks/source-comparison.md)
- [Daily context log for health trends](tasks/daily-context-log.md)
- [Exclude wellness history from backup](tasks/exclude-wellness-history-from-backup.md)
- [Health Connect optional Wellness summaries](tasks/health-connect-optional-wellness-data.md)
- [Health history cache](tasks/health-history-cache.md)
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
- [Screen-time and sleep comparison](tasks/screen-time-sleep-comparison.md)
- [Settings permission consolidation](tasks/settings-permission-consolidation.md)
- [Settings tab swipe navigation](tasks/settings-tab-swipe-navigation.md)
- [Sleep and next-morning vitals comparison](tasks/sleep-vital-association.md)
- [Tonight overview](tasks/night-overview.md)
- [Tracking service state](tasks/tracking-service-state.md)
- [VO₂ max trend](tasks/vo2-max-trend.md)
- [Workout days and next-night sleep](tasks/workout-sleep-comparison.md)
- [Workout power, speed, and cadence insights](tasks/workout-power-cadence-insights.md)

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
- Show time windows, units, source, and sample coverage for derived comparisons; distinguish missing data from measured zero.
- Do not infer causation from observational correlations or combine unlike measures into an opaque readiness score.
