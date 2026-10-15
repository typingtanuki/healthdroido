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

Starting tracking now leaves `running` false until the service starts successfully. Service startup failures clear the enabled state, and sticky restarts restore `running` only after location updates are registered.
