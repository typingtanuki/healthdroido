# Getting started

1. Install JDK 17 or newer and Android Studio with Android SDK platform 35.
2. Open this repository in Android Studio and allow Gradle to sync, or install Gradle and run commands from the repository root.
3. Build the Android app:

   ```sh
   ./gradlew :composeApp:assembleDebug
   ```

4. In Android Studio, run the `composeApp` Android configuration on an emulator or device.

The shared Compose entry point is `composeApp/src/commonMain/kotlin/com/github/typingtanuki/healthdroido/App.kt`. iOS builds additionally require macOS and Xcode.
