# Project structure

- `androidApp/` — Android application, manifest, Health Connect declarations, and application packaging.
- `composeApp/src/commonMain/` — shared Compose UI and pure calculations (`App.kt`, `HealthCalculations.kt`).
- `composeApp/src/commonTest/` — common unit tests for platform-independent calculations.
- `composeApp/src/androidMain/` — Android activity, Health Connect permissions, record queries, and derived summaries.
- `composeApp/src/iosMain/` — iOS Compose view-controller entry point; health-data access is not implemented there yet.
- `gradle/` — Gradle wrapper and version catalog.
- `docs/tutorials/` — learning-oriented setup.
- `docs/how-to/` — task-oriented contributor instructions.
- `docs/reference/` — stable project and health-data facts.
- `docs/explanation/` — design and architecture context.

The Android app module depends on the shared Compose library. Android-specific Health Connect code lives in `MainActivity`; shared UI receives simple `HealthWidget` values and does not call Health Connect directly.
