# Tracking service state

Make the tracking status reflect whether Android's location service is actually collecting samples, including startup failures and system restarts.

## Scope

- Trace service start, stop, sticky restart, permission revocation, and Android process/service termination paths.
- Update persisted tracking state only when service setup succeeds or fails, and keep the UI state consistent after lifecycle changes.
- Preserve the user's enabled preference separately from whether the service is currently running.

## Acceptance criteria

- A failed service start never leaves the UI reporting active tracking.
- A successful sticky restart restores the correct running state, or reports a clear stopped state if tracking cannot resume.
- Tests or a repeatable Android validation procedure cover success and failure transitions.

## Implementation status

Starting tracking leaves `running` false until the service starts successfully. Startup failures clear the activity-tracking setting, and sticky restarts set `running` only after location updates are registered. When the app returns to the foreground, it re-syncs the service if activity or weather tracking remains opted in; this recovers after stops that do not trigger a sticky restart. A force-stop or reboot still requires the user to open the app, and manufacturer battery policies can still interrupt collection.
