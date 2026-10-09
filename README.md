# healthdroido

healthdroido is a Kotlin Multiplatform app for viewing health data available on Android and, eventually, importing data from third-party providers such as Garmin Connect into Android Health Connect.

## Status

This repository is a buildable starter structure. The current UI is a placeholder: Health Connect access, provider integrations, persistence, and data synchronization are not implemented.

## Build and lint

Requires JDK 17+, Android SDK (platform 35), and a recent Gradle installation. On macOS, Xcode is required to build iOS targets.

```sh
./gradlew :composeApp:assembleDebug
./gradlew ktlintCheck
./gradlew ktlintFormat
```

See [Getting started](docs/tutorials/getting-started.md) and [AGENTS.md](AGENTS.md).

## Documentation

Documentation follows the [Diátaxis](https://diataxis.fr/) structure:

- [Tutorials](docs/tutorials/) — guided learning
- [How-to guides](docs/how-to/) — task-focused instructions
- [Reference](docs/reference/) — technical facts and contracts
- [Explanation](docs/explanation/) — context and design rationale
