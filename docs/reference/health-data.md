# Health data and calculated summaries

Android reads Health Connect records only after the user grants the relevant category permissions. The dashboard renders immediately while metrics load in the background; pending widgets show progress indicators, and a retry action appears if loading fails. Reads are performed in `MainActivity`; this app does not upload or persist a separate copy of these records. The Linux desktop target currently has no health-data provider.

## Dashboard categories

| Category | Records shown |
| --- | --- |
| Activity | Steps, distance, active/total calories, floors, elevation, exercise, optional intensity minutes |
| Sleep | Latest sleep session with recorded stage breakdown and selectable 7-, 14-, or 30-night history |
| Vitals | Heart rate, heart-rate variability (RMSSD), resting heart rate, blood pressure, glucose, oxygen saturation, respiratory rate, temperature |
| Body | Weight, height, body fat, lean mass, bone mass, body water, basal metabolic rate |

The Android-only **Wellness** tab separately uses optional Usage access for today's and last-seven-days screen time and per-app foreground durations, plus optional Notification access for locally counted notification posts and daily per-app counts. It shows top apps by screen time and noisiest apps by notification count; these features do not use Health Connect. See [Use the Wellness tab](../how-to/use-wellness-tab.md) for permissions and retention.

The latest-record lookup searches a rolling 29-day time range by default; when optional Health Connect history access is granted, it searches all available history, so older height records can be used for BMI and the reference weight range. Sleep, oxygen-saturation, respiratory-rate, weight-change, and overlap record reads paginate through Health Connect results. Direct-record cards show the latest record's source app and last-modified time when metadata is available. Package names are shown if Android cannot resolve an app label. Direct-record cards flag possible same-type readings from other apps within five minutes of the latest record; this is a near-time warning, not proof of a duplicate. Aggregate cards identify Health Connect as the aggregate source; chart histories may include multiple apps and are not attributed per data point. The **Total calories** widget also shows the latest basal metabolic rate as a comparison reference when that record permission is granted; BMR is not a calorie-intake recommendation.

Activity intensity uses the pre-release [AndroidX Health Connect 1.2.0-alpha06 API](https://developer.android.com/reference/androidx/health/connect/client/records/ActivityIntensityRecord), is separately opt-in, and appears only when the installed Health Connect version supports it. Its daily value and daily history use Health Connect's aggregate intensity-minutes metric (vigorous activity counts twice); missing dates stay blank, while a recorded zero remains zero. A recorded 7-day total reports how many days had data. Unsupported feature, denied permission, and empty-data states are shown separately; this is not a fitness prescription. Choose 7-, 14-, or 30-day ranges for daily charts, sleep history/averages, oxygen-saturation history, and heart-rate variability. The latest sleep widget shows durations for stages recorded by the source; stage types not present in that record show as unavailable, not zero. Durations come from only the latest selected session and overlapping intervals are counted once. HRV history shows the mean of recorded RMSSD measurements per local day; missing days are left blank. HRV varies with the person and measurement conditions and is not a diagnosis or population comparison. The weekly step average still compares the latest completed week with the previous one. Heart-rate and respiratory-rate charts remain fixed at 24-hour hourly buckets. Daily charts use daily buckets; oxygen saturation shows daily min–max; respiratory rate shows hourly min–max. Charts use a zero baseline and display an average line. Sparse body measurements are not charted.

## Derived values

| Summary | Inputs and rule | Availability |
| --- | --- | --- |
| Adult BMI | `weightKg / heightMeters²`; category boundaries: below 18.5, 18.5–<25, 25–<30, and 30+ | Requires latest readable weight and height records plus both read permissions |
| Adult reference weight range | `18.5 × height²` to `24.9 × height²` kilograms | Requires a latest readable height record and its read permission |
| 7-day step average | Average daily steps over the last seven completed local dates; shown alongside the preceding seven-day average | Requires step read permission; an empty daily aggregate is treated as zero |
| 14-night sleep average | Mean duration across nights with recorded sleep in the displayed 14-night window; sessions are assigned to their start date | Requires sleep read permission; nights without recorded sleep are excluded from the mean |
| 30-day weight change | Newest minus oldest weight reading in the prior 30 days; only shown when readings have distinct timestamps | Requires weight read permission and at least two readings |
| Pulse pressure | Systolic minus diastolic pressure, in mmHg, from the latest blood-pressure record | Requires blood-pressure read permission |

BMI and its weight range are adult screening references, not a diagnosis or personalized target. BMI may be unsuitable for children and adolescents, pregnancy, or some muscular body types. The app does not collect age or pregnancy status, so it cannot provide those adjustments. Calculated cards should not be treated as medical advice.

## Daily steps target

Open **Settings** to set or clear an optional daily step target from 1 to 100,000. It is stored locally on the device. The **Steps today** widget shows today's progress against it; the **7-day steps average** compares the daily average with the same target. This is a personal goal, not medical advice.

## Optional automatic activity tracking

Android users can opt into location tracking from the Detected tab. Passive tracking requests location updates about every five minutes; user-started workout recording requests them about every 30 seconds and uses more battery. Accepted samples remain in a rolling 24-hour on-device buffer, which is checked hourly for movement segments stopped for at least 30 minutes. The Detected tab shows tracking state and the latest accepted location fix's time and accuracy. A clear-data control stops tracking and deletes the location buffer, last-fix metadata, weather samples, and all detected activities. It heuristically labels walk/run/cycle from average speed and stores detections locally for review; each shows start/end time, duration, distance, and approximate GPS ascent when altitude is available. Optional hourly weather context sends coordinates rounded to about 1 km to Open-Meteo and stores modeled weather locally; a device barometer is preferred for pressure where available, with modeled pressure clearly labeled otherwise. Samples are associated with activities by timestamp and retained for up to 90 days. No historical backfill is performed for missed hours. Environmental values are not health measurements. Users can confirm, edit details, dismiss/restore, add manual entries, or delete activities. No route is shown; even workout-mode samples are not a dependable route or precise distance. It does not create Health Connect records. Location and detection data are not uploaded. See [Use automatic activity tracking](../how-to/use-auto-activity-tracking.md) for thresholds, limitations, and stop controls.

## Permissions and empty states

Health Connect record permissions are requested per category and declared in `androidApp/src/main/AndroidManifest.xml`. A card says **Permission needed** until its record permission is granted; use the category's permission button to grant access. Health Connect normally limits access to the 30 days before the app first received permission. Where supported, the app offers a separate **Allow older history access** action; it is optional and its grant is shown in the dashboard. Without that grant, an empty result may mean no record in the recent query window or data outside the accessible history, not necessarily that no older record exists. With history access enabled, empty states mean no matching record was returned for the dates queried. In either case, a source app may also not have synced to Health Connect.

If Health Connect is unavailable on Android, the app explains whether it needs installing/enabling or updating and hides category permission requests that cannot work. The Linux desktop target has no Health Connect integration. Empty history-chart slots indicate no data for those dates; they are distinct from recorded zero values.
