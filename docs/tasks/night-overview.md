# Tonight overview

Provide an end-of-day summary of what was recorded today, with hourly vital readings shown as journal-style sparklines rather than latest single readings.

## Scope

- Summarize available daily activity, completed workouts, wellness summaries, and other relevant day events without conflating separate sources.
- Show today's hourly vital readings as journal-style sparklines, with recorded-hour coverage; do not substitute the latest single reading or invent a readiness score.
- Distinguish scheduled medication reminders from user-confirmed dose events if dose logging is implemented.
- Show the time until Android's next reported alarm-clock event without presenting it as predicted sleep duration or a complete alarm list.
- Reuse existing summaries and handle incomplete or still-changing days transparently.

## Acceptance criteria

- Daily totals use the device's local calendar date and identify incomplete coverage.
- Health Connect workouts and local detections remain separately attributed.
- Missing values, permission gaps, and recorded zero are distinct.
- The overview is not presented as a medical assessment and does not imply causation.
- Alarm timing is labeled as time until the next reported alarm, never as a prediction that the user will sleep or that the alarm will sound.

## Implementation status

Added a Tonight view under the Android Overview destination with today's Health Connect steps, optional Wellness totals, hourly vital sparklines, activities dated by local start time, and user-entered medication schedules with recorded dose statuses. Health Connect workouts and on-device activities remain separately labeled; scheduled reminders never imply alert delivery or dose-taking. The view also shows the time until Android's next reported alarm-clock event, refreshed on foreground resume, tab entry, and alarm-change broadcasts; it is not a sleep prediction and does not verify whether the alarm will sound. The value stays in memory only. Overview values reuse existing records/widgets.
