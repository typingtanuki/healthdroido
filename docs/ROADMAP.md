# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities reflect user clarity, correction of false positives, and privacy before adding more data sources or metrics.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals (including daily RMSSD HRV trends), and body measurements, including derived summaries, paginated record reads, optional older-history access, selectable 7-, 14-, and 30-day trends for daily charts, sleep, and oxygen saturation, recorded sleep-stage details for the latest session, recent workout sessions with available unambiguous distance/energy details, optional Health Connect intensity minutes when supported, and a locally stored daily steps target shown on steps widgets and their histograms.
- Direct-record cards show the latest source and last-modified time, with a warning for other sources reporting the same metric within five minutes. Aggregate histories may combine sources and are not attributed per data point.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows daily and weekly screen time, top apps by foreground use, and daily/weekly notification counts and noisiest apps when the user grants the corresponding optional system access. Widget visibility can be managed in Settings, including hiding data-empty widgets in one action. Dashboard widgets use thin gold outlines.
- Optional Android background location tracking keeps a rolling 24-hour point buffer, shows tracking status and last-fix quality, and heuristically detects walks, runs, and cycles. Separately opt-in hourly Open-Meteo context uses coordinates rounded to about 1 km, prefers device barometer pressure, and shows labeled temperature/pressure trends with detected activities and in a dedicated Weather tab with current conditions and 24-hour temperature and pressure widgets. User-started workout recording increases sampling frequency to about 30 seconds. Locally stored detections can be reviewed, edited, dismissed/restored, or deleted; users can also add manual activities. All tracking data can be cleared, and activities remain separate from Health Connect.

## Prioritized improvements

- [Avoid double-counting overlapping sleep sessions](tasks/avoid-overlapping-sleep-duration.md)
- [Preserve weather data deletion during pending requests](tasks/preserve-weather-data-deletion.md)
- [Scale weather trend charts to their data](tasks/scale-weather-trend-charts.md)

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
