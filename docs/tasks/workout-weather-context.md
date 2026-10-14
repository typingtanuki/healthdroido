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

## Status: completed

Detected activities already show stored weather samples from their exact interval. Recent Health Connect workout details now reuse that same inclusive start-to-end window; unmatched intervals show no weather summary. Temperature and pressure units and provider/barometer source labels are retained. Existing `WeatherContextTest` coverage checks interval boundaries, samples spanning an activity, out-of-window samples, and missing-provider/pressure cases.
