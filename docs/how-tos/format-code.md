# Format and check Kotlin code

Kotlin formatting conventions are recorded in `.editorconfig` and use the ktlint style.

The ktlint plugin is declared in the Gradle build but is not applied to the project, so `ktlintCheck` and `ktlintFormat` tasks are currently unavailable. Check task availability before relying on either command. Do not report those checks as passing until the plugin is wired into the relevant modules.

For current changes, review the Kotlin formatting against `.editorconfig`, then run:

```sh
git diff --check
./gradlew :androidApp:assembleDebug :composeApp:compileKotlinMetadata
```

See [AGENTS.md](../../AGENTS.md) for the maintained contributor workflow.
