# Product roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities reflect user clarity, correction of false positives, and privacy before adding more data sources or metrics.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals, and body measurements, including derived summaries and selectable 7-, 14-, and 30-day trends for daily charts, sleep, and oxygen saturation.
- Direct-record cards show the latest source and last-modified time, with a warning for other sources reporting the same metric within five minutes. Aggregate histories may combine sources and are not attributed per data point.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Optional Android background location tracking keeps a rolling 24-hour point buffer, shows tracking status and last-fix quality, and heuristically detects walks, runs, and cycles. Locally stored detections can be reviewed, edited, dismissed/restored, or deleted; users can also add manual activities. All tracking data can be cleared, and activities remain separate from Health Connect.

## Prioritized improvements

### 1. Improve activity capture for user-started workouts

Offer a user-controlled higher-frequency location mode while actively recording a workout, with clear battery and privacy trade-offs. Keep coarse five-minute background sampling for passive detection; do not imply that it produces a precise route or distance.

### 2. Make Health Connect history reads complete and transparent

Paginate record queries so large histories are not silently truncated. Explain Health Connect's historical-access limits and distinguish data outside the available window from a genuinely empty history.

### 3. Add a configurable daily steps target

Add a Settings control for the user's daily step target, validate the value, and store it locally. Show progress toward the target in steps-related widgets, including today's steps and the 7-day average, without treating the target as medical advice.

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
