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
- [How-to: Add a Health Connect metric](docs/how-tos/add-a-health-metric.md)
- [How-to: Use Garmin Connect data](docs/how-tos/use-garmin-connect.md)
- [How-to: Use automatic activity tracking](docs/how-tos/use-auto-activity-tracking.md)
- [How-to: Use the Wellness tab](docs/how-tos/use-wellness-tab.md)
- [How-to: Get step-target notifications](docs/how-tos/use-step-target-notifications.md)
- [How-to: Use the medication notebook](docs/how-tos/use-medication-notebook.md)
- [How-to: Record daily context in the Journal](docs/how-tos/use-health-journal.md)
- [How-to: Review nearby readings from different sources](docs/how-tos/compare-health-reading-sources.md)
- [How-to: Customize dashboard widgets](docs/how-tos/customize-widgets.md)
- [How-to: Format and check code](docs/how-tos/format-code.md)
- [Reference: Health data and calculations](docs/reference/health-data.md)
- [Product roadmap](docs/ROADMAP.md), with [implementation task briefs](docs/tasks/)
- [Reference: Project structure](docs/reference/project-structure.md)
- [Explanation: Architecture](docs/explanations/architecture.md)
- [Explanation: Personal recovery trends](docs/explanations/recovery-insights.md)
- [Explanation: Widget design decisions](docs/explanations/widget-design-decisions.md)
- [Explanation: Feature list](docs/explanations/feature-list.md)
- [Reference: Dependencies](docs/reference/dependencies.md)
- [Reference: Database schema](docs/reference/database-schema.md)
- [Reference: CLI](docs/reference/cli.md)
- [Reference: Configuration](docs/reference/configuration.md)
- [Reference: Data models](docs/reference/data-models.md)
- [Reference: ADR register](docs/reference/adr.md)
- [Investigations](docs/investigations/README.md)
  - [Investigation: Additional health metrics and practical wellness insights](docs/investigations/health-metrics-and-insights.md)
- [Release notes](docs/RELEASE_NOTES.md)

Contributor instructions: [AGENTS.md](AGENTS.md).

## License

Copyright (c) 2026 Clerc Mathias. Licensed under the [MIT License](LICENSE).
