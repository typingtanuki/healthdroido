# Dose logging for medication reminders

Allow users to record whether a scheduled medication dose was taken, skipped, or left unconfirmed.

## Scope

- Extend user-entered reminder schedules with explicit per-occurrence dose status.
- Do not treat a delivered reminder as a taken dose, and do not infer schedules or dose events from imported directions.
- Consider manual logging for as-needed doses without inventing a schedule or dosage advice.
- Keep medication logs local by default and make edits/deletion clear.

## Acceptance criteria

- Each scheduled occurrence can be marked taken, skipped, or unconfirmed and corrected later.
- Missed or dismissed notifications do not automatically become missed doses.
- The Journal distinguishes scheduled reminders from user-recorded dose events.
- Retention, backup exclusion, and clear-data behavior are documented.

## Implementation status

Added per-occurrence Taken, Skipped, and Unconfirmed controls to scheduled Journal rows. Only user selection changes a saved status; an untouched occurrence stays unrecorded/Unconfirmed, and notification delivery or dismissal does not alter it. Status events live in the local medication notebook preferences, which are already excluded from backup/device transfer; deleting the medication removes its events. As-needed (unscheduled) dose entry is not included, so no schedule or event is inferred.
