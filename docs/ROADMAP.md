# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities reflect user clarity, correction of false positives, and privacy before adding more data sources or metrics.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals, and body measurements, including derived summaries, paginated record reads, optional older-history access, selectable 7-, 14-, and 30-day trends for daily charts, sleep, and oxygen saturation, and a locally stored daily steps target shown on steps widgets.
- Direct-record cards show the latest source and last-modified time, with a warning for other sources reporting the same metric within five minutes. Aggregate histories may combine sources and are not attributed per data point.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows daily and weekly screen time, top apps by foreground use, and daily/weekly notification counts and noisiest apps when the user grants the corresponding optional system access. Widget visibility can be managed in Settings, including hiding data-empty widgets in one action.
- Optional Android background location tracking keeps a rolling 24-hour point buffer, shows tracking status and last-fix quality, and heuristically detects walks, runs, and cycles. User-started workout recording increases sampling frequency to about 30 seconds. Locally stored detections can be reviewed, edited, dismissed/restored, or deleted; users can also add manual activities. All tracking data can be cleared, and activities remain separate from Health Connect.

## Prioritized improvements

- [Activity intensity summaries](tasks/activity-intensity.md)
- [Activity weather and pressure context](tasks/activity-weather-context.md)
- [Heart-rate variability trends](tasks/hrv-trends.md)
- [Personal recovery and derived trends](tasks/personal-recovery-insights.md)
- [Sleep-stage breakdowns](tasks/sleep-stage-breakdown.md)
- [Target-aware histogram colors](tasks/target-aware-histograms.md)
- [Thin gold widget borders](tasks/widget-borders.md)
- [Workout detail widgets](tasks/workout-details.md)

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
