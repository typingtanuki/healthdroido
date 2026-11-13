# Architecture

healthdroido has a shared Compose dashboard with Android and Linux desktop entry points. Android obtains user consent through Health Connect, reads dashboard records in `MainActivity`, and passes `HealthWidget` values to the shared UI. At launch, `MainActivity` loads the last rendered dashboard snapshot from `DashboardWidgetCache` before refreshing Health Connect; available cached values remain visible alongside refresh indicators. Successful permission-aware dashboard reads replace the cache. It contains rendered widgets and chart data rather than raw Health Connect records, stays in private local storage, and is excluded from backup and device transfer. The Journal page continues to load only the selected local week and combines permitted Health Connect data with existing on-device activities, weather samples, medication schedules, and user-entered daily context. Daily context is stored locally by `DailyContextStore`. A separate private SQLite `HealthHistoryCache` retains up to 365 local dates of daily Health Connect summaries and selected dated comparison inputs, syncing the previous two local dates once per day and preserving older cached dates. It starts from the first sync rather than backfilling; failed reads do not overwrite cached values. Cached sleep powers exploratory comparisons with explicit daily-context answers and selected paired insights; cached body metrics and workout series support their respective trend widgets. Optional Health Connect hydration, nutrition, and mindfulness summaries are queried on demand in Wellness and are not copied into the app cache. The Linux desktop target runs that shared UI as a shell without a health-data provider. Pure calculations live in common code. On Android, the opt-in activity-transition receiver keeps passive GPS requests off while still and enables five-minute fixes during recognized movement; workout tracking retains 30-second fixes. Weather-only tracking uses network location hourly and samples barometric pressure briefly around each weather request.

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
    ActivityRecognition["<strong>Google Play services Activity Recognition</strong><br/>[External system]<br/><br/>Delivers low-power activity transitions"]:::externalSystem
    OpenMeteo["<strong>Open-Meteo</strong><br/>[External system]<br/><br/>Returns modeled weather for rounded coordinates"]:::externalSystem

    subgraph Healthdroido_Boundary["healthdroido"]
        direction TB
        AndroidApp["<strong>Android app</strong><br/>[Container: Android]<br/><br/>Reads Health Connect and displays health dashboard"]:::internalSystem
        LinuxApp["<strong>Linux desktop app</strong><br/>[Container: JVM desktop]<br/><br/>Runs shared dashboard UI without a health-data provider"]:::internalSystem
    end

    User -->|Uses| AndroidApp
    User -->|Uses| LinuxApp
    Garmin -->|Writes supported records| HealthConnect
    AndroidApp -->|Reads after user permission| HealthConnect
    AndroidApp -->|Registers motion transitions after permission| ActivityRecognition
    AndroidApp -->|Sends rounded hourly weather requests when opted in| OpenMeteo
    class Healthdroido_Boundary boundary;
```

Garmin Connect is an optional upstream source: it shares supported records one-way into Health Connect. healthdroido reads them through the same Health Connect interface as other sources; see [Use Garmin Connect data](../how-tos/use-garmin-connect.md).

## Android data flow

```mermaid
flowchart TB
    classDef person fill:#08427B,stroke:#073B6E,color:#FFFFFF;
    classDef internalSystem fill:#1168BD,stroke:#0F5DAA,color:#FFFFFF;
    classDef externalSystem fill:#999999,stroke:#888888,color:#FFFFFF;
    classDef boundary fill:none,stroke:#444444,stroke-dasharray: 5 5,color:#444444;

    User["<strong>Device user</strong><br/>[Person]"]:::person
    HealthConnect["<strong>Android Health Connect</strong><br/>[External system]"]:::externalSystem
    ActivityRecognition["<strong>Google Play services Activity Recognition</strong><br/>[External system]"]:::externalSystem
    AndroidLocation["<strong>Android location providers</strong><br/>[External system]"]:::externalSystem
    OpenMeteo["<strong>Open-Meteo</strong><br/>[External system]"]:::externalSystem
    subgraph Android_App_Boundary["Android app"]
        direction TB
        MainActivity["<strong>MainActivity</strong><br/>[Component]<br/><br/>Requests scoped permissions and reads dashboard records"]:::internalSystem
        JournalLoader["<strong>Journal loader</strong><br/>[Component]<br/><br/>Loads one selected local week from permitted records and local stores"]:::internalSystem
        DailyContextStore["<strong>DailyContextStore</strong><br/>[Component]<br/><br/>Stores user-entered dated context locally"]:::internalSystem
        DashboardWidgetCache["<strong>DashboardWidgetCache</strong><br/>[Component]<br/><br/>Stores rendered dashboard snapshots locally"]:::internalSystem
        HealthHistoryCache["<strong>HealthHistoryCache</strong><br/>[Component]<br/><br/>Stores dated Journal summaries for up to 365 days"]:::internalSystem
        ComposeApp["<strong>Compose App</strong><br/>[Component]<br/><br/>Renders shared widgets, journal, and controls"]:::internalSystem
        TrackingService["<strong>LocationTrackingService</strong><br/>[Component]<br/><br/>Samples location only during movement/workouts; uses network location hourly for weather and samples pressure briefly"]:::internalSystem
        MotionReceiver["<strong>ActivityTransitionReceiver</strong><br/>[Component]<br/><br/>Starts or stops passive location sampling on motion transitions"]:::internalSystem
        LocalData["<strong>On-device preferences</strong><br/>[Component]<br/><br/>Stores tracking, Wellness, settings, and cached dashboard data"]:::internalSystem
    end

    User -->|Grants permissions and uses| MainActivity
    MainActivity -->|Reads dashboard records| HealthConnect
    MainActivity -->|Registers transitions after physical-activity permission| ActivityRecognition
    ActivityRecognition -->|Delivers walk, run, cycle, and still transitions| MotionReceiver
    JournalLoader -->|Reads selected-week records| HealthConnect
    MainActivity -->|Provides dashboard and journal data| ComposeApp
    MainActivity -->|Loads cached values and saves refreshed dashboard| DashboardWidgetCache
    MainActivity -->|Loads and saves context| DailyContextStore
    MainActivity -->|Daily sync of permitted recent data| HealthHistoryCache
    DailyContextStore -->|Persists in app-local preferences| LocalData
    DashboardWidgetCache -->|Persists private, backup-excluded snapshot| LocalData
    HealthHistoryCache -->|Persists private, backup-excluded dated summaries| LocalData
    User -->|Starts or stops tracking| ComposeApp
    ComposeApp -->|Controls| TrackingService
    TrackingService -->|Stores samples and detections| LocalData
    TrackingService -->|GPS while moving/workouts; network location hourly for weather| AndroidLocation
    TrackingService -->|Sends rounded coordinates only for opted-in weather| OpenMeteo
    LocalData -->|Activity, weather, and medication state| JournalLoader
    LocalData -->|Activity and Wellness state| ComposeApp
    class Android_App_Boundary boundary;
```

Health Connect, movement classification, raw location samples, usage, and notification data stay on-device; opted-in weather requests send only rounded coordinates to Open-Meteo, never to an app server. The Linux desktop entry point does not access Android APIs or Health Connect. Permission requests stay category-scoped because health records are sensitive. Derived values are display-only; BMI uses adult reference thresholds and is not a diagnosis. Keep these diagrams and the [health-data reference](../reference/health-data.md) in sync when data flow changes.
