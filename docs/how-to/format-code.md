# Format and check Kotlin code

Run the repository's ktlint check before committing:

```sh
./gradlew ktlintCheck
```

To apply safe automatic formatting, run:

```sh
./gradlew ktlintFormat
```

The rules live in `.editorconfig`. Re-run `ktlintCheck` after formatting.
