# Workout weather context

## Goal

Show available temperature and pressure context near recent detected or recorded activity sessions.

## Implementation tasks

- Match activity intervals to stored weather samples by timestamp and define the matching window.
- Reuse existing labels that distinguish modeled weather from device-barometer pressure.
- Omit unmatched or stale values rather than guessing; show source and units.
- Test boundary timestamps, missing samples, and activities spanning multiple samples.

## Acceptance criteria

- Context is shown only for a defensible timestamp match.
- Environmental values are not presented as health measurements or causal explanations.
