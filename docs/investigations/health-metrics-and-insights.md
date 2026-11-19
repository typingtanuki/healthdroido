# Additional health metrics and practical wellness insights

**Recommendation:** build source-aware overnight trends and habit comparisons before requesting new permissions. The data can show that something changed relative to the user's usual readings. It cannot reliably tell whether the cause is illness, psychological stress, training, disrupted sleep, or a change in how the device measured it.

This is a repository and evidence review, not an implementation or clinical validation. It compares the app's Android manifest, read paths, shared calculations, and [current metric reference](../reference/health-data.md) with the [Health Connect record catalog](https://developer.android.com/health-and-fitness/health-connect/data-types) and the locally resolved `connect-client:1.2.0-alpha06` artifact ([version pin](../../gradle/libs.versions.toml)). The record classes and relevant feature symbols below exist in that artifact; no live exporter/device was tested. An SDK class is not proof that a provider, wearable, or companion app supplies data.

## Current inputs and decisions

| Area | What the app already has | What is still missing |
| --- | --- | --- |
| Vitals | Heart rate, RMSSD HRV, resting heart rate, respiratory rate, SpO₂, body temperature, BP, glucose and VO₂ max; Morning shows hourly overnight HR, HRV, SpO₂ and respiratory readings plus an in-sleep HRV mean against 14 prior recorded sleep nights | Like-for-like overnight trends with sample timing and device/source continuity. A timestamp in the Morning chart's 18:00–06:00 window is not necessarily during sleep. |
| Sleep | Recorded durations, stages, bedtime/wake variability, 7/14/30-night history and exploratory sleep comparisons with workouts, vitals, context and screen time | Timing relative to a personal goal, pre-sleep foreground use, and stage coverage before interpreting recorded awake time |
| Activity | Steps, distance, calories, elevation, floors, exercise, optional intensity minutes and same-type/source workout comparisons for power, speed and cadence; local movement is separate | Moderate and vigorous minutes separately, workout HR/effort, and accessible alternatives to steps |
| Body and spot readings | Weight/BMI, composition and trends, individual BP/glucose histories, pulse pressure | Comparable measurement conditions and smoothing that preserves gaps and source changes |
| Wellness and Journal | Optional logged fluids, nutrition (energy, protein, caffeine), mindfulness, foreground apps, notifications, music and weather; user-entered illness, stress, caffeine, alcohol, unusual routine and notes | Time-of-day logging patterns and meaningful comparisons with how the user felt; no measurement of hydration status or perceived stress |

The [existing Personal trends and For review surfaces](../explanations/recovery-insights.md#current-implementation) are the starting point. `personalBaselineWidget` in [`MainActivity.kt`](../../composeApp/src/androidMain/kotlin/com/github/typingtanuki/healthdroido/MainActivity.kt) groups today's positive readings and the preceding 30 complete local days by date, then compares daily means with a prior median at seven measured days; **both HRV and resting HR use daily means** and sources can mix. The current HRV review note is based on a ≥50% deviation, ≥14 baseline days and ≥3 current-day readings. Sleep review compares two seven-night means with ≥5 recorded nights each and a decrease of ≥2 hours. These are existing informational rules, not validated alert thresholds. Do not treat either as evidence of illness or stress. The current seven-day steps average can treat empty aggregate days as zero; do not reuse that for an activity-change finding.

### System context for the investigation

```mermaid
flowchart LR
    User["Device user<br/>Person"]
    Exporter["Companion apps e.g. Garmin Connect<br/>External system"]
    HC["Android Health Connect<br/>External system"]
    App["healthdroido on Android<br/>Software system"]
    Exporter -->|Writes supported measurements| HC
    User -->|Grants category access| HC
    App -->|Reads permitted records| HC
    User -->|Records optional Journal context| App
    App -->|Shows on-device summaries| User
```

The Linux target has no Health Connect provider. See [architecture](../explanations/architecture.md) for caches and optional external weather requests. Use the [Garmin sharing guide](../how-tos/use-garmin-connect.md) and [Garmin's supported sharing list](https://support.garmin.com/en-GB/?faq=JToBEy0jfe6pIygark2Ui5) to verify an exporter; do not infer Health Connect support from a metric being visible in a vendor app.

## Derived metrics using existing access

### Data quality

Treat unsupported, permission denied/revoked, no record, insufficient coverage, and stale data as separate states. Show measured time separately from sync/refresh time, actual source and sample counts, and known device and method where metadata permits. A source app is not necessarily a single device: avoid pooling across known device, method, measurement-site or sampling regime changes; if comparability is unknown, label it or suppress the finding. Deduplicate before comparing, use Health Connect's recommended [aggregates](https://developer.android.com/health-and-fitness/health-connect/aggregate-data) where their semantics fit, and keep source-sensitive observations separate. Missing values are neither zeros nor proof of non-wear or normal health. Refer to [historical access limits](https://developer.android.com/health-and-fitness/health-connect/read-data#read-older-data); prefer bounded, paginated reads and do not require older-history access merely to show a trend.

Test synthetic fixtures for duplicate/overlapping sessions, sparse vs dense series, timestamp and time-zone changes (including DST, travel, and midnight), app/provider and device swaps, late arrivals, and permission revocation. Separately smoke-test real exporters and document what they actually emit, including whether one reported daily/nightly estimate or a series is available. The app's opportunistic history cache and rendered startup cache are not continuous monitoring; do not build a new finding from stale cached widgets, and hide any affected insight when access is revoked. Store only necessary summaries locally, outside backup/transfer, with retention and clear/reset controls; no raw health data in logs or analytics.

### Overnight vitals

- Within **completed recorded sleep intervals**, derive one comparable nightly HR and respiratory-rate summary and reuse the RMSSD measurements. For dense HR, aggregate into equal covered time bins before summarizing so bursts of samples do not dominate. Keep a source-provided single nightly estimate distinct from a derived within-sleep value; only assign it to a night if its timestamp/interval and exporter meaning justify it. Keep recorded resting HR separate from sleeping HR and do not derive RMSSD from BPM samples.
- Show separate last-night values, median of prior comparable nights, deltas in bpm, breaths/min or ms, and an optional typical band (e.g. interquartile range). Weight nights equally. A reasonable *prototype data gate* is ≥14 comparable measured nights of the prior 30 complete nights, excluding the evaluated interval, with per-metric nightly coverage rules. This is a stability check, not a medical cutoff. If a record cannot be aligned or there is no recent eligible night, show why, not a substitute from daytime. An overnight view must not silently merge with calendar-day Journal summaries.
- Show recorded SpO₂ and body temperature as descriptive history, with provenance, measurement conditions/site if known, and gaps. Do not estimate desaturation event counts, time below a threshold, apnea, fever, or a diagnosis from sparse readings. Keep skin-temperature deltas separate if added later.

### Sleep and movement

| Metric | Calculation and limit | Useful action |
| --- | --- | --- |
| Sleep schedule and opportunity | Build on existing timing variability: show bedtime/wake spread over 7/30 nights, optionally compare workdays and free days if the user labels them, and compare recorded sleep duration against the user's own goal. Handle times around midnight on a circular clock. Report recorded awake minutes only where stages cover enough of a session; do not treat session bounds as measured time in bed or stages as clinical sleep quality. | Try a consistent sleep/wake window if practical; don't call a goal gap measured sleep debt. |
| Late screen use | Union covered, unlocked, interactive foreground intervals in a defined window (e.g. two hours before recorded main sleep start), then compare sleep timing/duration on adequately paired nights. Use Usage Events only where the period is available; do not substitute daily totals or treat gaps as zero minutes. | Try an earlier screen wind-down and see whether the pattern repeats. The app cannot say what caused the change. |
| Activity mix | Show separate recorded moderate/vigorous duration, walking or sport mix by recorded exercise type, and measured weekdays and recent vs prior complete weeks. Do not label minutes with no steps as sedentary: the phone may be off-body and the user may be active without stepping. | Compare the week with a personal activity goal; count only recorded activity and give non-step activity equal visibility. |
| Comparable workout effort | Pair same-source workout HR with pace/speed or power over clearly identified, overlapping segments of repeated same-type sessions. Derive pace as time/distance only with a supported distance and a named elapsed or moving-time definition. Separate route/terrain/weather effects where available; do not infer max HR, fitness decline, training readiness or injury risk. | Compare similar workouts rather than chasing a generic heart-rate target. |

### Logged and body metrics

- **What was logged, and when:** use existing `NutritionRecord` and `HydrationRecord` access to show source-separated timing of logged caffeine and fluids, plus fiber and sodium where fields are supplied. Display counts and field coverage; absent nutrient values are not zeros. Do not guess timing inside long intervals or interpret incomplete logs as diet, intake adequacy, a deficit, or dehydration. If the same source has enough comparable paired observations, offer a caffeine timing/sleep comparison, not a caffeine limit or an attribution.
- **Comparable measurement history:** preserve individual readings and add BP posture/site, glucose specimen and relation to meals, body-temperature site and VO₂ max measurement method where known. Show an optional rolling median for weight with comparable measurements and visible raw readings/gaps; no inferred body composition changes from weight alone. Do not estimate HbA1c, glucose time-in-range from spot checks, hydration status from body water mass, or make diagnosis/treatment recommendations from isolated readings.

## Additional retrievable records and fields

### New records

| Candidate | Access and actual availability | Value and limits |
| --- | --- | --- |
| Skin-temperature deviations | `SkinTemperatureRecord`, `READ_SKIN_TEMPERATURE`, [feature gate](https://developer.android.com/health-and-fitness/health-connect/features/skin-temperature) `FEATURE_SKIN_TEMPERATURE`. Check an actual exporting app. | Show timestamped or nightly deltas, measurement site and source. Baseline is optional and exporter-defined; no assumed absolute/core temperature or fever threshold. Keep delta series separate across devices or reference changes. |
| Planned exercise and richer completed workouts | `PlannedExerciseSessionRecord`, `READ_PLANNED_EXERCISE`, [feature gate](https://developer.android.com/health-and-fitness/health-connect/features/training-plans) `FEATURE_PLANNED_EXERCISE`. Existing `ExerciseSessionRecord` also exposes optional populated laps/segments under Exercise access. | Show plans alongside actual sessions with explicit completion links when present; show recorded laps, durations and reps where provided. No invented plan matching or assumptions about compliance. |
| Wheelchair pushes | `WheelchairPushesRecord`, `READ_WHEELCHAIR_PUSHES`, needs a compatible exporter. | Daily and weekly recorded push counts are a standalone accessibility metric, not steps-equivalent or calories. |

Do not request new permissions for fields already available (e.g. [moderate/vigorous duration aggregates](https://developer.android.com/health-and-fitness/health-connect/aggregate-data), laps, nutrient fields or measurement context). For each actual new record, add a dedicated permission rationale, use feature checks where required, handle empty/denied results, and update the [Play health data declaration](https://developer.android.com/health-and-fitness/guides/health-connect/publish/declare-access) if distributing through Play.

### Sensitive expansions

- **Cycle context:** separate opt-in, read-only history for recorded period/flow, basal body temperature, ovulation tests, cervical mucus and intermenstrual bleeding, conditional on a privacy and exporter review. These are available record types with separate scopes (period and flow share `READ_MENSTRUATION`); basal temperature is distinct from skin and body temperature. Do not request sexual-activity records without a separate user need. Do not predict fertility/pregnancy or feed these records into Review; avoid sensitive notifications and backup. Mention normal cycle variation as a possible confounder in general copy without collecting cycle records for that purpose.
- **Workout routes:** existing exercise sessions can carry GPS route data. The pinned SDK exposes `PERMISSION_READ_EXERCISE_ROUTES`; implement according to the [route guide's access/consent flow](https://developer.android.com/health-and-fitness/health-connect/features/exercise-routes), not the generic catalog's singular permission entry. Check actual vendor exports first. Request routes only from a foreground, user-initiated workout detail; never read third-party routes in background. Consider an on-device map or GPS-derived splits only if coverage and precision justify them; no upload or durable raw route cache.
- **Vendor and clinical data:** ordinary fitness records do not expose Garmin Body Battery, perceived stress, raw beat-to-beat/ECG waveforms, or a diagnostic sleep-apnea index. Not derivable from sampled BPM and RMSSD. [Garmin Health API](https://developer.garmin.com/gc-developer-program/health-api) is a different, approved integration that can expose vendor metrics; evaluate demand, consent, approval and operational cost separately. The app already imports medication summaries via optional [Health Connect Medical Records](https://developer.android.com/health-and-fitness/health-connect/medical-records); further FHIR categories such as labs or conditions are separate scopes and require an authorized writer and a display-only use case. Neither broad clinical access nor proprietary score reconstruction is a prerequisite for wellness insights.

## What the app can recommend

### Recommendation design

| Pattern | Reasonable, low-stakes suggestion | What not to conclude |
| --- | --- | --- |
| Recent nights differ from the user's comparable baseline (e.g. higher sleeping HR or respiratory rate and lower HRV) | “Two recent nights differ from your usual readings. Check watch fit/sync and note how you feel. Recent hard exercise, poor sleep, travel, alcohol, medication changes or illness can all affect these readings.” If the user feels unwell, suggest paying attention to symptoms and seeking qualified advice if concerned, regardless of the chart. | “You may be getting sick,” risk percentage, infection or contagiousness, testing/isolation directives, all-clear from normal or missing readings |
| User reports stress or low energy, with or without a vital change | “You marked stress on three days this week. Would you like to review sleep and routines or log what helped?” Offer a break or a wind-down routine as an option, not treatment. | HRV equals emotional stress; anxiety or burnout diagnosis; no stress because HRV was stable |
| Shorter/less regular recorded sleep or repeat association with late screen use | “On nights with more logged late screen use, recorded sleep started later. Try an earlier wind-down if you want to see whether it helps.” Show counts, window and comparison. | Insomnia, sleep apnea or a causal claim; forcing a bedtime or a universal target |
| Repeated unusual or inconsistent vitals | “Check the device, measurement conditions and source. If the readings persist or concern you, discuss them with a clinician.” Keep any general advice to seek urgent help for severe symptoms independent of sensor thresholds and locale-appropriate. | Automated triage or reassurance; treatment changes; wrist SpO₂ or skin temperature substituting for a clinical measurement |

Start with an **opt-in, in-app-only** addition to For review, not a push alert. Prototype requiring a consistent direction on ≥2 of the latest 3 completed nights with sufficient recent baseline coverage for each shown signal; missing nights don't count or get replaced with older observations. Show supporting values, differences, coverage, and links to records, not a score. Co-movement (especially sleeping HR and HRV) is not independent confirmation. Pick and document any per-signal noise floors only after reviewing real measurement variation; the number of nights is a UX guardrail, not a validated physiological threshold. Dismiss or disable the card and offer an editable Journal check-in; never show a green “healthy” state. Before enabling beyond preview, evaluate false-review burden, stale/delayed sync, switching sources, common confounders, and whether users interpret it as diagnosis or all-clear. No disease claims without separate prospective clinical and regulatory evaluation; a disclaimer alone would not make such a feature appropriate (see [FDA general wellness guidance](https://www.fda.gov/media/90652/download), a US example).

### Check-ins

Use explicit, editable Journal answers and optional self-reported energy or symptoms. Keep self-reports visibly separate from device data. Match by explicitly labeled dates (e.g. evening check-in date → following sleep interval), show paired counts and missingness, require enough observations in each comparison group, and retain “not recorded” as unknown. Start with the existing context/sleep comparison conventions where the temporal alignment fits; do not join by a similarly named date that uses the overnight 06:00 boundary instead. Compare sleep and similar-source vital patterns on logged days; never learn clinical labels from these observations. Do not add automatic reminders or imply that non-response means no symptoms.

### Evidence and limits

- **Illness:** a [prospective study using a consistent Fitbit device and dedicated model](https://formative.jmir.org/2024/1/e53716) found 63 confirmed respiratory infections among 512 tested alerts; 153 of 665 alerts were not tested. The authors report positive predictive values of 4–10% across their outcomes in that cohort, and cite hard exercise, poor sleep, stress and excess alcohol among possible false-positive explanations. These estimates do not transfer to this app's opportunistic, mixed-exporter inputs. Missing alerts also cannot rule out illness.
- **Stress:** [a real-world HRV and perceived-stress study](https://humanfactors.jmir.org/2022/3/e33754) found only a small association; the strongest main-study time-window models explained about 2.2% of variance. Self-report is more appropriate for what the person felt; physiology can provide separate context, not a proxy.
- **Sleep and SpO₂:** the [AASM consumer sleep technology position statement](https://aasm.org/advocacy/position-statements/consumer-sleep-technology) distinguishes tracking from clinical evaluation. The [FDA pulse oximeter guide](https://www.fda.gov/consumers/consumer-updates/pulse-oximeter-basics) highlights effects of skin pigmentation, circulation and other conditions, and says to consider symptoms, not rely on the reading alone. These limitations apply even if the dashboard displays a precise-looking number.

## Delivery

Implementation is tracked under Beads epic `health-6x9`; run `bd list --parent health-6x9` for its child issues and `bd ready` for unblocked work. Start with source/coverage (`health-6x9.1`) and overnight trends (`health-6x9.2`); habit and activity work can proceed independently once the required data contracts exist. The new Review logic (`health-6x9.3`) follows the vital trends and is gated on evaluation. New provider access comes after real export checks and privacy review, not as a requirement for the first useful release.
