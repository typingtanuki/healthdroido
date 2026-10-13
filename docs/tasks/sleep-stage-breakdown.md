# Add sleep-stage breakdowns

## Goal

Expand the existing sleep session and duration widgets with recorded awake, light, deep, and REM stage durations.

## Scope

- Summarize stage intervals from `SleepSessionRecord` only when the source provides them.
- Add a stage visualization or compact duration breakdown without implying all devices measure the same stages equally.
- Preserve the current total sleep and multi-night views.

## Acceptance criteria

- Missing stages are shown as unavailable, not as zero time.
- Stage durations are limited to the selected sleep session/date and are not double-counted across overlapping sessions.
- Users can distinguish source-provided stage classifications from derived totals.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
