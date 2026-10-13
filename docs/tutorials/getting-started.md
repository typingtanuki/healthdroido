# Getting started

Build and explore the health dashboard on Android or Linux desktop.

## Before you begin

Install JDK 21 or newer and Android SDK platform 37. Android Studio can install the SDK platform and provide a device or emulator. Health Connect must also be available on the device to read health records.

## Build and launch

From the repository root:

```sh
./gradlew :androidApp:assembleDebug
```

In Android Studio, run the `androidApp` configuration on an Android device or emulator. Or install the debug APK on a connected device:

```sh
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

## Grant access and explore

1. Open one of the Activity, Sleep, Vitals, or Body tabs.
2. Select that tab's permission button. Health Connect presents the requested read permissions; approve only the data you want the app to access.
3. Return to the dashboard. Cards show the latest available records and, where supported, recent charts or calculated summaries.
4. Swipe left or right across the cards to move between tabs, or select a tab directly.

For example, granting Body access enables available weight and height records. When both are present within the readable date window, the dashboard can calculate BMI and an adult reference weight range. Calculated values are informational, not medical advice.

On Linux, run the shared UI shell with no health-data provider:

```sh
./gradlew :composeApp:run
```

Health Connect data access is Android-only.

Next: [Add a Health Connect metric](../how-to/add-a-health-metric.md), or consult the [health-data reference](../reference/health-data.md).
