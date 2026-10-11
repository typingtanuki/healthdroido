# Product roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities reflect user clarity, correction of false positives, and privacy before adding more data sources or metrics.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals, and body measurements, including derived summaries and selectable 7-, 14-, and 30-day trends for daily charts, sleep, and oxygen saturation.
- Direct-record cards show the latest source and last-modified time, with a warning for other sources reporting the same metric within five minutes. Aggregate histories may combine sources and are not attributed per data point.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Optional Android background location tracking keeps a rolling 24-hour point buffer, shows tracking status and last-fix quality, and heuristically detects walks, runs, and cycles. Locally stored detections can be reviewed, corrected by type, dismissed/restored, or deleted; all tracking data can be cleared. They remain separate from Health Connect.

## Prioritized improvements

No remaining items from the initial roadmap.

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
