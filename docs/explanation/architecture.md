# Architecture

healthdroido is a small, read-only dashboard with one shared Compose UI and platform-specific data access. The Android app obtains user consent through Health Connect, reads records in `MainActivity`, computes display summaries, and passes presentation values to `App`. Pure BMI and pulse-pressure calculations live in common code so they can be tested without Android. The iOS target currently renders the shared UI with empty data.

## System context

```mermaid
C4Context
    title healthdroido system context
    Person(user, "Device user", "Reviews health records and controls access")
    System_Boundary(appBoundary, "healthdroido") {
        System(app, "Health dashboard", "Kotlin Multiplatform and Compose")
    }
    System_Ext(healthConnect, "Android Health Connect", "Stores records and mediates user-granted access")
    Rel(user, app, "Views summaries and selects category permissions")
    Rel(app, healthConnect, "Reads permitted health records")
```

## Runtime containers

The Android and iOS targets are separate app builds. Health Connect is only connected to the Android build; the iOS target is a UI shell, not a HealthKit integration.

```mermaid
C4Container
    title healthdroido runtime containers
    Person(user, "Device user")
    System_Boundary(appBoundary, "healthdroido") {
        Container(androidApp, "Android app", "Android APK · Kotlin", "Shared Compose dashboard plus Android Health Connect reader")
        Container(iosApp, "iOS app", "iOS framework · Kotlin/Compose", "Shared dashboard UI; data provider not implemented")
    }
    System_Ext(healthConnect, "Android Health Connect", "User-authorized health record provider")
    Rel(user, androidApp, "Uses")
    Rel(user, iosApp, "Uses")
    Rel(androidApp, healthConnect, "Reads records after permission is granted")
```

## Android components

```mermaid
C4Component
    title Android app components
    Container_Boundary(android, "Android app") {
        Component(activity, "MainActivity", "Android / Kotlin", "Requests category permissions, reads Health Connect, builds widget state")
        Component(calculations, "HealthCalculations", "Common Kotlin", "Pure BMI, adult reference range, and pulse-pressure calculations")
        Component(compose, "App", "Compose Multiplatform", "Displays tabs, cards, charts, and calculated summaries")
    }
    System_Ext(healthConnect, "Android Health Connect", "Health record and permission API")
    Rel(activity, healthConnect, "Requests access and reads records")
    Rel(activity, calculations, "Calculates derived values")
    Rel(activity, compose, "Supplies widgets and granted-permission state")
```

## Data flow and boundaries

1. `MainActivity` checks Health Connect availability and reads the granted permission set.
2. The UI requests only the missing permissions for the selected category.
3. After permission changes, `MainActivity` queries allowed records and constructs `HealthWidget` values.
4. Common Compose code renders values and histories without depending on Health Connect types.
5. Pure calculations operate on numeric measurements; no extra database or network service is involved.

Permission requests stay category-scoped because health records are sensitive. Derived values are display-only. In particular, BMI uses adult reference thresholds and is not a diagnosis. Keep architecture diagrams, permission descriptions, and the [health-data reference](../reference/health-data.md) in sync when the data flow changes.
