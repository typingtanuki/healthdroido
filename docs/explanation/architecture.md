# Architecture

healthdroido is a small dashboard with a shared Compose UI and Android-specific data access. The Android app obtains user consent through Health Connect, reads records in `MainActivity`, computes display summaries, and passes presentation values to `App`. Pure BMI and pulse-pressure calculations live in common code so they can be tested without Android. The iOS target currently renders the shared UI with empty data.

## System context

```text
[Garmin device] -> [Garmin Connect] -> [Android Health Connect]
                                           | records after consent
                                           v
[Device user] -> [healthdroido dashboard]
  views summaries and grants Health Connect read permissions
```

Garmin Connect is an optional upstream source: it shares supported records one-way into Health Connect. healthdroido reads them through the same Health Connect interface as any other source; see [Use Garmin Connect data](../how-to/use-garmin-connect.md).

## Runtime containers

The Android and iOS targets are separate app builds. Health Connect and optional location tracking are only connected to the Android build; the iOS target is a UI shell, not a HealthKit integration.

```text
                    +-------------------------+
                    |      healthdroido        |
                    |                         |
[Device user] ---->| [Android app]            |----> [Android Health Connect]
     uses           | Shared Compose dashboard|      Reads after permission
                    | plus Health Connect      |      is granted
                    | reader                   |
[Device user] ---->| [iOS app]                |
     uses           | Shared dashboard UI;    |
                    | data provider absent    |
                    +-------------------------+
```

## Android components

```text
[Device user] -> [Compose App] -> start/stop -> [LocationTrackingService]
                      ^                                |
                      | widget/activity data           | stores points and detections
                      |                                v
[MainActivity] <------+                     [On-device preferences]
      | reads Health Connect
      v
[Android Health Connect]

[UsageStatsManager] -- Usage access --> [Wellness widgets]
[NotificationListenerService] -- counts only --> [Local daily counts]

[HealthCalculations] -> pure BMI and pulse-pressure results -> MainActivity
```

## Data flow and boundaries

1. `MainActivity` checks Health Connect availability and reads the granted permission set; category requests remain scoped.
2. It queries permitted records and passes `HealthWidget` values to the shared UI.
3. If the user opts in, `LocationTrackingService` runs as a location foreground service and stores location samples locally for 24 hours.
4. Hourly heuristic detection saves finished activities locally; the Detected tab displays them without writing to Health Connect.
5. The Android-only Wellness tab reads UsageStatsManager data and counts notification posts locally; it stores no notification contents.
6. Health, location, usage, and notification-count data are not uploaded or copied to an app server.

Permission requests stay category-scoped because health records are sensitive. Derived values are display-only. In particular, BMI uses adult reference thresholds and is not a diagnosis. Keep these diagrams, permission descriptions, and the [health-data reference](../reference/health-data.md) in sync when the data flow changes.
