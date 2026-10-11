# Product roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities reflect user clarity, correction of false positives, and privacy before adding more data sources or metrics.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals, and body measurements, including charts and derived summaries.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Optional Android background location tracking keeps a rolling 24-hour point buffer and heuristically detects walks, runs, and cycles. Detected activities are stored locally, separately from Health Connect.

## Prioritized improvements

### 1. Show data source and freshness

Display the source of readings where available (for example, Garmin Connect) and when data last updated. This helps users understand gaps and identify overlapping records from multiple apps. Avoid silently combining duplicate values without a clear rule.

### 2. Improve tracking status and privacy controls

Show whether tracking is active and the timestamp/quality of the last location fix. Provide clear pause/stop controls and a way to delete stored location samples and detected activities. Make retention periods explicit; location samples currently use a rolling 24-hour buffer, while saved detections remain on-device until app data is cleared or the app is uninstalled.

### 3. Add activity details

Show start and end time, duration, distance, and elevation for each detected activity. Consider route maps only if sampling can support them: the current approximately five-minute location interval is too coarse for a dependable detailed route. Keep any increase in sampling user-controlled and explain its battery and privacy impact.

### 4. Add selectable trends and time ranges

Allow users to choose periods and compare weekly/monthly patterns instead of relying only on fixed chart windows. Keep chart calculations and empty-data behavior documented and tested.

### 5. Clarify permissions and missing data

Explain which permission is needed for each category, where users can grant it, and why a card may be empty. Distinguish “no measurement recorded” from “permission not granted,” provider unavailable, or data not yet synced.

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
