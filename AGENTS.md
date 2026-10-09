# Agent instructions

## Build

- Build the Android app with `./gradlew :composeApp:assembleDebug` (requires JDK 17+ and Android SDK platform 35).
- Build shared code with `./gradlew :composeApp:compileKotlinMetadata`.
- iOS targets require macOS and Xcode; use `./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64` on Apple Silicon.

## Lint

- Check Kotlin and Gradle Kotlin scripts with `./gradlew ktlintCheck`.
- Apply formatting with `./gradlew ktlintFormat`.
- Keep formatting settings in `.editorconfig`; do not suppress violations without a clear reason.

## Documentation

- Follow Diátaxis: tutorials teach, how-to guides solve tasks, reference documents facts, and explanations give context.
- Put docs under `docs/tutorials/`, `docs/how-to/`, `docs/reference/`, or `docs/explanation/`.
- Update README links when adding key docs. Prefer concise Markdown and runnable, verified commands.
