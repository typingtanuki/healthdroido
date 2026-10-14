# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities favor useful connections between existing data, clear treatment of missing data, and privacy over adding metrics for their own sake.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals (including daily RMSSD HRV trends), and body measurements, with derived summaries, paginated reads, optional older-history access, selectable trends, sleep stages, recent workout sessions, optional intensity minutes, and a locally stored step target.
- Direct-record cards show source and last-modified time when available. Record-based HRV, oxygen-saturation, and respiratory-rate histories show source by interval; Health Connect aggregate histories disclose when per-interval attribution is unavailable.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows screen time and notification summaries with optional system access.
- Optional Android location tracking heuristically detects activities. Opt-in hourly Open-Meteo weather context and device barometer pressure can be associated with detections. Tracking data can be reviewed and cleared locally.
- Android's お薬手帳 tab starts a local JAHIS 2.6 prescription-history import; current-use classification and reminders remain under development.

## Prioritized improvements

Items are listed alphabetically and linked to implementation task briefs. They are proposals, not scheduled work.

- [Japanese medication notebook import and tracking](tasks/japanese-medication-notebook.md): develop the JAHIS QR import into a local medication history with careful current-use labeling and opt-in reminders.

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
- Show time windows, units, source, and sample coverage for derived comparisons; distinguish missing data from measured zero.
- Do not infer causation from observational correlations or combine unlike measures into an opaque readiness score.
