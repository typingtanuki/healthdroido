# Add a Health Connect metric

This guide adds an Android-read metric to an existing dashboard category. Health Connect access and the shared UI are intentionally kept in their current platform/shared layers.

## 1. Declare the read permission

Add the record's Android permission to `androidApp/src/main/AndroidManifest.xml`. Add the corresponding `HealthPermission.getReadPermission(...)` entry to that category's set in `MainActivity.permissionsByCategory`.

The tab's permission button requests only the permissions in that set. Keep the manifest declaration and runtime permission entry in sync.

## 2. Build the card

In `composeApp/src/androidMain/kotlin/com/github/typingtanuki/healthdroido/MainActivity.kt`, add a `widget(...)` call to the appropriate list in `refreshData()`:

- pass the record type and timestamp selector;
- format the latest record in the value lambda;
- provide a history query and short `historyLabel` only if a chart is useful;
- keep sparse measurements such as body weight free of daily charts.

For aggregate daily values, use the existing `daily(...)` helper. For record-specific derived values, reuse a Health Connect record query rather than introducing another storage layer.

## 3. Add calculations carefully

Put pure calculations shared with tests in `composeApp/src/commonMain/.../HealthCalculations.kt`. Validate inputs and add a focused test under `composeApp/src/commonTest/`. Keep derived summaries clearly identified as calculations, and document their time windows and assumptions in [Health data and calculations](../reference/health-data.md).

## 4. Verify

Build the Android app and compile shared metadata:

```sh
./gradlew :androidApp:assembleDebug :composeApp:compileKotlinMetadata
```

Run common tests on Linux with `./gradlew :composeApp:desktopTest`. On Android, grant only the relevant category's permission and confirm both populated and missing-data states; the Linux UI shell has no Health Connect provider.
