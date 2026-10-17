# Night overview

Provide an end-of-day summary of what was recorded today and the latest available personal health readings.

## Scope

- Summarize available daily activity, completed workouts, wellness summaries, and other relevant day events without conflating separate sources.
- Present current-day readings as individual measurements with source, freshness, and coverage; do not invent a readiness score.
- Distinguish scheduled medication reminders from user-confirmed dose events if dose logging is implemented.
- Reuse existing summaries and handle incomplete or still-changing days transparently.

## Acceptance criteria

- Daily totals use the device's local calendar date and identify incomplete coverage.
- Health Connect workouts and local detections remain separately attributed.
- Missing values, permission gaps, and recorded zero are distinct.
- The overview is not presented as a medical assessment and does not imply causation.
