# healthdroido

healthdroido is a Kotlin Multiplatform health dashboard for Android and Linux desktop. On Android it reads user-authorized records from Health Connect and displays Activity, Sleep, Vitals, and Body cards, including derived summaries, plus a week-paged Journal combining available health readings, on-device activity context, and optional user-entered daily context. The Linux desktop app currently provides the shared UI shell; Health Connect data access is Android-only.

## Build

Requires JDK 21+ and Android SDK platform 37. Build the Android application with:

```sh
./gradlew :androidApp:assembleDebug
```

The APK is written to `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Run the Linux desktop app with:

```sh
./gradlew :composeApp:run
```

Build shared metadata with:

```sh
./gradlew :composeApp:compileKotlinMetadata
```

## Documentation

Documentation follows [Diátaxis](https://diataxis.fr/):

- [Tutorial: Getting started](docs/tutorials/getting-started.md)
- [How-to: Add a Health Connect metric](docs/how-to/add-a-health-metric.md)
- [How-to: Use Garmin Connect data](docs/how-to/use-garmin-connect.md)
- [How-to: Use automatic activity tracking](docs/how-to/use-auto-activity-tracking.md)
- [How-to: Use the Wellness tab](docs/how-to/use-wellness-tab.md)
- [How-to: Get step-target notifications](docs/how-to/use-step-target-notifications.md)
- [How-to: Use the medication notebook](docs/how-to/use-medication-notebook.md)
- [How-to: Record daily context in the Journal](docs/how-to/use-health-journal.md)
- [How-to: Review nearby readings from different sources](docs/how-to/compare-health-reading-sources.md)
- [How-to: Customize dashboard widgets](docs/how-to/customize-widgets.md)
- [How-to: Format and check code](docs/how-to/format-code.md)
- [Reference: Health data and calculations](docs/reference/health-data.md)
- [Product roadmap](docs/ROADMAP.md), with [future implementation task briefs](docs/tasks/)
- [Reference: Project structure](docs/reference/project-structure.md)
- [Explanation: Architecture](docs/explanation/architecture.md)
- [Explanation: Personal recovery trends](docs/explanation/recovery-insights.md)
- [Explanation: Feature list](docs/explanation/feature-list.md)
- [Reference: Dependencies](docs/reference/dependencies.md)
- [Reference: Configuration](docs/reference/configuration.md)
- [Reference: Data models](docs/reference/data-models.md)
- [Reference: ADR register](docs/reference/adr.md)
- [Investigations](docs/invetigations/)
- [Release notes](docs/RELEASE_NOTES.md)

Contributor instructions: [AGENTS.md](AGENTS.md).
