# Architecture

healthdroido has a shared Compose dashboard with Android and Linux desktop entry points. Android obtains user consent through Health Connect, reads records in `MainActivity`, computes display summaries, and passes `HealthWidget` values to the shared UI. The Linux desktop target runs that shared UI as a shell without a health-data provider. Pure calculations live in common code.

## System context

```mermaid
flowchart TB
    classDef person fill:#08427B,stroke:#073B6E,color:#FFFFFF;
    classDef internalSystem fill:#1168BD,stroke:#0F5DAA,color:#FFFFFF;
    classDef externalSystem fill:#999999,stroke:#888888,color:#FFFFFF;
    classDef boundary fill:none,stroke:#444444,stroke-dasharray: 5 5,color:#444444;

    User["<strong>Device user</strong><br/>[Person]"]:::person
    Garmin["<strong>Garmin Connect</strong><br/>[External system]<br/><br/>Shares supported records"]:::externalSystem
    HealthConnect["<strong>Android Health Connect</strong><br/>[External system]<br/><br/>Stores user-authorized health records"]:::externalSystem

    subgraph Healthdroido_Boundary["healthdroido"]
        direction TB
        AndroidApp["<strong>Android app</strong><br/>[Container: Android]<br/><br/>Reads Health Connect and displays health dashboard"]:::internalSystem
        LinuxApp["<strong>Linux desktop app</strong><br/>[Container: JVM desktop]<br/><br/>Runs shared dashboard UI without a health-data provider"]:::internalSystem
    end

    User -->|Uses| AndroidApp
    User -->|Uses| LinuxApp
    Garmin -->|Writes supported records| HealthConnect
    AndroidApp -->|Reads after user permission| HealthConnect
    class Healthdroido_Boundary boundary;
```

Garmin Connect is an optional upstream source: it shares supported records one-way into Health Connect. healthdroido reads them through the same Health Connect interface as other sources; see [Use Garmin Connect data](../how-to/use-garmin-connect.md).

## Android data flow

```mermaid
flowchart TB
    classDef person fill:#08427B,stroke:#073B6E,color:#FFFFFF;
    classDef internalSystem fill:#1168BD,stroke:#0F5DAA,color:#FFFFFF;
    classDef externalSystem fill:#999999,stroke:#888888,color:#FFFFFF;
    classDef boundary fill:none,stroke:#444444,stroke-dasharray: 5 5,color:#444444;

    User["<strong>Device user</strong><br/>[Person]"]:::person
    HealthConnect["<strong>Android Health Connect</strong><br/>[External system]"]:::externalSystem

    subgraph Android_App_Boundary["Android app"]
        direction TB
        MainActivity["<strong>MainActivity</strong><br/>[Component]<br/><br/>Requests scoped permissions and reads records"]:::internalSystem
        ComposeApp["<strong>Compose App</strong><br/>[Component]<br/><br/>Renders shared widgets and controls"]:::internalSystem
        TrackingService["<strong>LocationTrackingService</strong><br/>[Component]<br/><br/>Opt-in location tracking and activity detection"]:::internalSystem
        LocalData["<strong>On-device preferences</strong><br/>[Component]<br/><br/>Stores tracking, Wellness, and settings data"]:::internalSystem
    end

    User -->|Grants permissions and uses| MainActivity
    MainActivity -->|Reads authorized records| HealthConnect
    MainActivity -->|Provides widget values| ComposeApp
    User -->|Starts or stops tracking| ComposeApp
    ComposeApp -->|Controls| TrackingService
    TrackingService -->|Stores samples and detections| LocalData
    LocalData -->|Activity and Wellness state| ComposeApp
    class Android_App_Boundary boundary;
```

Health Connect, location, usage, and notification data stay on-device; the app does not upload them to an app server. The Linux desktop entry point does not access Android APIs or Health Connect. Permission requests stay category-scoped because health records are sensitive. Derived values are display-only; BMI uses adult reference thresholds and is not a diagnosis. Keep these diagrams and the [health-data reference](../reference/health-data.md) in sync when data flow changes.
