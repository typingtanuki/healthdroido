# Command-line interfaces

## Developer CLI

The repository uses the Gradle Wrapper (`./gradlew`) for build and test tasks. It accepts standard Gradle task names and Gradle options; the project-specific commonly used tasks are:

| Command | Behavior |
|---|---|
| `./gradlew :androidApp:assembleDebug` | Builds the Android debug APK. |
| `./gradlew :composeApp:run` | Runs the Linux desktop app (requires a graphical session). |
| `./gradlew :composeApp:compileKotlinMetadata` | Compiles shared Kotlin metadata. |
| `./gradlew :composeApp:desktopTest` | Runs shared JVM/desktop tests. |

Use `./gradlew --help` for Gradle's available flags and `./gradlew tasks` for tasks available in the checkout. No custom project CLI flags are defined.

Beads (`bd`) is used for repository issue tracking; its commands are documented in the project agent instructions, not exposed as an application CLI.

## End-user CLI

Not applicable. The project is a graphical Android and Linux desktop application and does not provide an end-user command-line interface.