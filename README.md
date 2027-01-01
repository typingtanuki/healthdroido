# healthdroido

Your health data, brought together.

<img src="icon.png" alt="healthdroido project logo" width="128">

healthdroido is a personal health and wellness dashboard for Android. It reads records you authorize in Health Connect and brings available activity, sleep, vital-sign, and body-measurement data into one place. Its week-paged Journal puts readings alongside local activity records and context you choose to enter.

Explore measurements and transparent summaries over time. healthdroido organizes recorded information; it does not diagnose conditions or recommend treatment.

## Features

- **Health dashboard:** Activity, Sleep, Vitals, and Body views with available measurements, history, source details, and derived summaries. Choose which dashboard widgets are visible in Settings.
- **Journal:** Review available readings, activities, weather, scheduled medication reminders, and dose statuses by local calendar week. Optionally record Yes, No, or Not recorded for illness, stress, caffeine, alcohol, or unusual routine, with a short note.
- **Personal trends:** View separate comparisons for HRV, resting heart rate, sleep, and workouts when the data and coverage are sufficient. The app does not combine them into a readiness score.
- **Optional Android features:** Location-based activity detection, hourly weather context, screen-time and notification summaries, active media-session duration, and step-target notifications. These features require their own opt-ins and relevant Android permissions.
- **Medication notebook:** Scan supported JAHIS prescription and over-the-counter medication QR codes, record current or past use, and set optional reminders from schedules you enter. The app does not infer a dose schedule from directions or provide medication advice.

## How health data reaches healthdroido

HealthDroido does not measure every value itself or connect directly to every wearable. Compatible apps and devices write records to Android Health Connect; healthdroido reads supported records only after you grant the corresponding permissions. It does not write health records back to Health Connect.

Garmin Connect can optionally share supported records to Health Connect. healthdroido then reads them through the same Health Connect interface as other sources. There is no direct Garmin account connection in healthdroido. See [Use Garmin Connect data](docs/how-tos/use-garmin-connect.md).

The Journal also combines local app data: location-based activity records when tracking is enabled, weather samples when weather collection is enabled, and context or medication statuses that you enter. These have separate permission and storage paths.

```mermaid
flowchart LR
    sources[Compatible apps and devices] -->|Supported records| hc[Android Health Connect]
    garmin[Garmin Connect] -->|Optional sharing| hc
    hc -->|User-authorized reads| app[healthdroido for Android]
    location[Opt-in on-device activity tracking] --> app
    journal[User-entered Journal context] --> app
    app --> views[Dashboard and Journal]
    app -->|Optional weather request with rounded coordinates| weather[Open-Meteo]
```

When Health Connect contains nearby readings of the same type from different sources, some detail views show the records side by side. They remain separate; the app does not merge them or decide which is correct.

## Supported measurements and summaries

The exact records shown depend on the source apps, Health Connect support, your permissions, and the records available on the device.

| Dashboard area | Examples | What the app shows |
| --- | --- | --- |
| Activity | Steps, distance, active and total calories, floors, elevation, exercise sessions, and optional intensity minutes | Daily totals, histories, and workout summaries where records are available |
| Sleep | Recorded sleep sessions and stages | Session duration, selectable history, and separate descriptive comparisons |
| Vitals | Heart rate, RMSSD heart-rate variability, resting heart rate, blood pressure, glucose, oxygen saturation, respiratory rate, body temperature, and VO₂ max | Latest readings and supported histories or summaries, with source and coverage details where available |
| Body | Weight, height, body fat, lean mass, bone mass, body water, and basal metabolic rate | Available measurements and histories; BMI and an adult reference weight range are calculated when the required records are available |

See [Health data and calculations](docs/reference/health-data.md) for supported record types, time windows, formulas, source handling, and missing-data rules. Calculated values such as BMI are informational adult references, not diagnoses or personal targets.

## Journal and optional Android features

The Android Journal displays one local Monday-to-Sunday week at a time. Its daily cards can include Health Connect readings, sleep, local activities, weather, medication reminders, and user-entered dose statuses. Daily context is stored locally and is not inferred from sensors or medication schedules. The [Journal guide](docs/how-tos/use-health-journal.md) explains the fields and controls.

Other optional features include:

- **Activity tracking:** A visible location foreground service uses location samples for heuristic walk, run, or cycle detection. It does not create a precise route or guarantee a classification. [Activity tracking guide](docs/how-tos/use-auto-activity-tracking.md)
- **Wellness:** Android Usage access supplies screen-time summaries; Notification access supplies notification counts and is also required for optional media-session tracking. Media tracking uses playback state and creator metadata, not audio. [Wellness guide](docs/how-tos/use-wellness-tab.md)
- **Step targets:** An optional daily goal can show progress and send at most one notification per local date. Background Health Connect reads and Android notification permission are required; Android may delay or skip checks. [Step-target guide](docs/how-tos/use-step-target-notifications.md)
- **Medication notebook:** QR scanning uses the camera and on-device decoding; no storage permission is requested. [Medication notebook guide](docs/how-tos/use-medication-notebook.md)

## Platforms and Health Connect

| Platform | Current capabilities |
| --- | --- |
| Android | Health Connect reads, Journal, and Android-specific tracking and permission features described above. The application package minimum is API 26; Health Connect itself requires Android 9 (API 28) or newer with Google Play services. |
| Linux desktop | Runs the shared Compose UI shell. It currently has no health-data provider and is not a data-connected equivalent of the Android app. |

On Android 14 and later, Health Connect is part of the system. On supported Android 9 through 13 devices, install the Health Connect app from Google Play. See Android's [Health Connect setup guide](https://developer.android.com/health-and-fitness/health-connect/get-started) for device-specific instructions.

## Install and get started

There is currently no APK published on the [GitHub releases page](https://github.com/typingtanuki/healthdroido/releases). Build the development APK from source:

```sh
git clone https://github.com/typingtanuki/healthdroido.git
cd healthdroido
./gradlew :androidApp:assembleDebug
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

The debug APK is for development, not a production-signed release. Android can update an existing installation only when the signing keys match. Replacing an installation signed with another key requires uninstalling it, which removes that app's local data.

After installing:

1. Make sure Health Connect is available for your Android version and that a compatible source app has synced the records you want to review. Granting access does not create historical records.
2. Open Activity, Sleep, Vitals, or More → Body. Use that page's permission action to grant only the Health Connect record categories you want healthdroido to read.
3. Return to the page and refresh or wait for its data to load. An empty state can mean no matching record is available in the queried period, the source has not synced, or permission is missing. Check Health Connect and the source app before interpreting an empty state.
4. Use More → Settings → Widgets to choose visible cards. Open More → Journal to review a week or enter optional daily context.

The [getting-started tutorial](docs/tutorials/getting-started.md) has the Android and Linux launch steps. See [Review nearby readings](docs/how-tos/compare-health-reading-sources.md) for source comparisons.

## Privacy and data handling

- Android Health Connect access is read-only and permission-scoped by data type. Health Connect records are not uploaded to an app server by healthdroido. You can grant or revoke access in Android settings. Revoking permission prevents further reads; it does not delete the original record from Health Connect or its source app.
- The Android app stores rendered dashboard values and chart data locally. A separate Journal history cache holds dated summaries for up to 365 local dates. The dashboard cache and history database are excluded from Android cloud backup and device transfer.
- Journal context, medication notebook data, activity-tracking records, Wellness notification counts, media history, and step-notification state are kept in app-local stores. The Android backup rules exclude these stores from cloud backup and device transfer. Backup exclusion is not an encryption guarantee.
- Activity tracking is opt-in and uses Android location access with an ongoing foreground-service notification. The optional weather feature sends coordinates rounded to about 0.01 degrees to Open-Meteo to request modeled weather; it does not send Health Connect records to that service.
- Medication QR data is decoded on-device. QR scanning requests camera permission only when you choose to scan and does not request storage permission.

For details about a feature's permissions and local data, see its linked guide above and the [architecture explanation](docs/explanations/architecture.md).

## Limitations

- Data availability depends on source-app sync, Health Connect support, and the permissions you grant. HealthDroido does not create missing source records.
- Query windows vary by card. Optional older-history access can extend some Health Connect queries, but it does not guarantee that a source has older records. See the [health-data reference](docs/reference/health-data.md).
- Readings from different sources may differ. Nearby comparisons preserve separate records and do not establish medical accuracy, causation, or which source is correct.
- Personal trends are descriptive and appear only when the documented data and coverage requirements are met. They are not diagnoses, medical advice, or exercise recommendations. See [Personal recovery trends](docs/explanations/recovery-insights.md).
- The Linux desktop target currently provides UI only; health-data access and Android device integrations are not available there.

## Documentation

### For users

- [Getting started](docs/tutorials/getting-started.md)
- [Customize dashboard widgets](docs/how-tos/customize-widgets.md)
- [Record daily Journal context](docs/how-tos/use-health-journal.md)
- [Use Garmin Connect data](docs/how-tos/use-garmin-connect.md)
- [Use automatic activity tracking](docs/how-tos/use-auto-activity-tracking.md)
- [Use the Wellness tab](docs/how-tos/use-wellness-tab.md)
- [Get step-target notifications](docs/how-tos/use-step-target-notifications.md)
- [Use the medication notebook](docs/how-tos/use-medication-notebook.md)
- [Review nearby readings from different sources](docs/how-tos/compare-health-reading-sources.md)
- [Health data and calculations](docs/reference/health-data.md)

### For contributors

- [Add a Health Connect metric](docs/how-tos/add-a-health-metric.md)
- [Format and check code](docs/how-tos/format-code.md)
- [Architecture](docs/explanations/architecture.md) and [project structure](docs/reference/project-structure.md)
- [Feature list](docs/explanations/feature-list.md) and [roadmap](docs/ROADMAP.md) with [implementation task briefs](docs/tasks/)
- [Widget design decisions](docs/explanations/widget-design-decisions.md)
- [Dependencies](docs/reference/dependencies.md) · [database schema](docs/reference/database-schema.md) · [data models](docs/reference/data-models.md)
- [CLI](docs/reference/cli.md) · [configuration](docs/reference/configuration.md) · [ADR register](docs/reference/adr.md)
- [Investigations](docs/investigations/README.md), including [additional health metrics and practical wellness insights](docs/investigations/health-metrics-and-insights.md)
- [Release notes](docs/RELEASE_NOTES.md)
- [Contributor instructions](AGENTS.md)

## Development

Build requirements: JDK 21 or newer and Android SDK platform 37. The `:composeApp:run` task also requires a graphical Linux session.

```sh
# Build the Android development APK
./gradlew :androidApp:assembleDebug

# Run the Linux desktop UI shell
./gradlew :composeApp:run

# Compile shared Kotlin metadata
./gradlew :composeApp:compileKotlinMetadata

# Run shared JVM tests on desktop
./gradlew :composeApp:desktopTest
```

The Android APK is written to `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. The ktlint plugin is declared but its tasks are not configured; see [format and check code](docs/how-tos/format-code.md) for current validation guidance.

## License

Copyright (c) 2026 Clerc Mathias. Licensed under the [MIT License](https://github.com/typingtanuki/healthdroido/blob/master/LICENSE).
