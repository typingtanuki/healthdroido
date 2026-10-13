# Agent instructions

## Build

- Build the Android app with `./gradlew :androidApp:assembleDebug` (requires JDK 21+ and Android SDK platform 37).
- Build shared metadata with `./gradlew :composeApp:compileKotlinMetadata`.
- Run the Linux desktop app with `./gradlew :composeApp:run` (requires JDK 21+ and a graphical Linux session).
- Run shared JVM tests with `./gradlew :composeApp:desktopTest`.

## Lint

- Formatting settings are in `.editorconfig`.
- The ktlint plugin is declared but its Gradle tasks are not currently configured; do not claim `ktlintCheck` or `ktlintFormat` passed unless those tasks are available.

## Documentation

- Follow Diátaxis: tutorials teach, how-to guides solve tasks, reference documents facts, and explanations give context.
- Put docs under `docs/tutorials/`, `docs/how-to/`, `docs/reference/`, or `docs/explanation/`.
- Keep the relevant docs current whenever behavior, calculations, permissions, architecture, or developer workflows change; update README links when adding key docs.
- Prefer concise Markdown, accurate Mermaid C4 diagrams where architecture is described, and runnable, verified commands.
