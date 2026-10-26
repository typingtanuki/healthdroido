# Project structure

- `androidApp/` — Android application, manifest, Health Connect declarations, and application packaging.
- `composeApp/src/commonMain/` — shared Compose UI and pure calculations (`App.kt`, `HealthCalculations.kt`).
- `composeApp/src/commonTest/` — common unit tests for platform-independent calculations.
- `composeApp/src/androidMain/` — Android activity, Health Connect permissions, record queries, and derived summaries.
- `composeApp/src/desktopMain/` — Linux desktop Compose entry point; it currently uses the shared UI without a health-data provider.
- `gradle/` — Gradle wrapper and version catalog.
- `docs/tutorials/` — learning-oriented setup.
- `docs/how-tos/` — task-oriented contributor instructions.
- `docs/reference/` — stable project and health-data facts.
- `docs/explanations/` — design and architecture context.

The Android app module depends on the shared Compose library. Android-specific Health Connect code lives in `MainActivity`; shared UI receives simple `HealthWidget` values and does not call Health Connect directly. The Linux desktop target runs the shared UI shell and does not access Health Connect.
