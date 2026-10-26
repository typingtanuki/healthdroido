# Dependencies

The project uses Kotlin Multiplatform and Compose Multiplatform. Android-specific dependencies declared in `composeApp/build.gradle.kts` include Health Connect, WorkManager, AndroidX Activity Compose, CameraX, and ZXing. The desktop target uses Compose Desktop; shared tests use Kotlin test. Exact versions are maintained in `gradle/libs.versions.toml` and Gradle plugin declarations.

No additional dependency inventory is maintained here; consult the version catalog for authoritative versions.