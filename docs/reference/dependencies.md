# Dependencies

Core direct dependencies verified in the version catalog and Gradle build scripts:

| Dependency | Purpose and project use | Version source |
|---|---|---|
| Kotlin Multiplatform | Compiles shared code and platform source sets. | `gradle/libs.versions.toml` |
| Compose Multiplatform | Shared UI, with Android and desktop targets. | `gradle/libs.versions.toml` |
| Android Gradle Plugin | Android application and multiplatform library builds. | `gradle/libs.versions.toml` |
| Health Connect client | Reads user-authorized Android health records. | `gradle/libs.versions.toml` |
| WorkManager | Schedules Android background work. | `gradle/libs.versions.toml` |
| AndroidX Activity Compose | Android activity integration for Compose. | `gradle/libs.versions.toml` |
| CameraX (camera2, lifecycle, view) | Medication QR scanner camera preview and lifecycle integration. | `gradle/libs.versions.toml` |
| ZXing core | Decodes medication QR codes. | `gradle/libs.versions.toml` |
| org.json | JSON processing on Android. | `gradle/libs.versions.toml` |
| Kotlin test | Shared unit tests. | Kotlin Gradle plugin |

Transitive dependencies and exact version values are intentionally left to the version catalog and Gradle dependency resolution.