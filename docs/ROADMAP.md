# Roadmap

This roadmap captures potential improvements for healthdroido. It is a prioritized direction, not a commitment or schedule. Priorities favor useful connections between existing data, clear treatment of missing data, and privacy over adding metrics for their own sake.

## Current capabilities

- Health Connect dashboard for activity, sleep, vitals (including daily RMSSD HRV trends), and body measurements, with derived summaries, paginated reads, optional older-history access, selectable trends, sleep stages, recent workout sessions, optional intensity minutes, and a locally stored step target.
- Direct-record cards show source and last-modified time when available; aggregate histories may combine sources without per-point attribution.
- Garmin Connect data can flow into the dashboard through Health Connect when Garmin sharing is enabled.
- Android-only Wellness tab shows screen time and notification summaries with optional system access.
- Optional Android location tracking heuristically detects activities. Opt-in hourly Open-Meteo weather context and device barometer pressure can be associated with detections. Tracking data can be reviewed and cleared locally.

## Prioritized improvements

Items are listed alphabetically and linked to implementation task briefs. They are proposals, not scheduled work.

- [Nutrition and hydration source evaluation](tasks/nutrition-hydration-source-evaluation.md): assess whether Health Connect nutrition/hydration data merits support and define quality safeguards before implementation.
- [Source-aware history charts](tasks/source-aware-history-charts.md): investigate source attribution for history points and present mixed-source data clearly.
- [User-entered activity context](tasks/user-entered-activity-context.md): explore optional on-device notes or perceived exertion linked to activities.
- [Workout weather context](tasks/workout-weather-context.md): pair recent activities with available timestamp-matched environmental context.

## Completed

- [Longer-window weight trend](tasks/longer-window-weight-trend.md): plots 90 days of actual weight measurements at their timestamps without interpolation, with source context and explicit sparse-data states.
- [Exploratory weather associations](tasks/exploratory-weather-associations.md): compares temperature groups with recorded sleep using opt-in, timestamp-matched samples and strict paired-night coverage; suppresses sparse comparisons and makes no causal claims.
- [At-a-glance insights](tasks/at-a-glance-insights.md): a full-width Vitals summary shows four independent existing comparisons with per-row windows and coverage; it remains informative when records or permissions are missing and introduces no combined score.
- [Activity and intensity weekly overview](tasks/activity-intensity-weekly-overview.md): seven-day completed local view combines daily steps and separate optional intensity totals with coverage.
- [Activity-to-sleep context](tasks/activity-sleep-context.md): each sleep start date shows that night's duration and the prior local date's exercise duration as descriptive context.
- [Personal trend summary](tasks/personal-trend-summary.md): Vitals summary surfaces existing HRV, resting-heart-rate, sleep, and workout summaries independently, with no composite score.
- [Sleep timing regularity](tasks/sleep-timing-regularity.md): reports bedtime and wake-time median absolute deviations for at least three of the last seven completed nights.
- [Weekly workout frequency and duration](tasks/weekly-workout-frequency-duration.md): counts Health Connect sessions Monday–Sunday locally, with overlap-unioned duration and no detected-activity mixing.
- [Chart context and missing-data clarity](tasks/chart-context-and-missing-data.md): history charts now show date endpoints and identify missing readings.
- [Detected tab organization](tasks/detected-tab-organization.md): tracking controls, weather, privacy/data information, and activities are grouped under headings.
- [Expandable widget detail](tasks/expandable-widget-detail.md): dashboard cards open a larger view with value, source/time details, and full-size history.
- [Widget consistency and context](tasks/widget-consistency-and-context.md): cards use a consistent title/value/support/chart order; personal comparisons state their time window and coverage.
- [Widget layout and visual hierarchy](tasks/widget-layout-and-visual-hierarchy.md): the previous two-column grid is retained and widget titles wrap across up to two lines.
- [Widget permission and empty states](tasks/widget-permission-and-empty-states.md): permission-needed, no-data, and unsupported states have distinct labels and relevant permission actions.
- [Widget redundancy review](tasks/widget-redundancy-review.md): reviewed current cards; retained charts, summaries, and source/coverage caveats that provide distinct or safety-relevant information.
- [Widget visibility settings navigation](tasks/widget-visibility-settings-navigation.md): widget toggles are grouped under dashboard category headings; bulk visibility actions remain available.

## Product guardrails

- Keep health and location data on-device unless a future feature has a clear need and explicit user consent.
- Do not present derived health summaries or activity labels as diagnoses or validated medical measurements.
- Prefer reviewing and explaining existing data over expanding the number of metrics.
- Show time windows, units, source, and sample coverage for derived comparisons; distinguish missing data from measured zero.
- Do not infer causation from observational correlations or combine unlike measures into an opaque readiness score.
