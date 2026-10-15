# Missed medication reminders

Define and implement the behavior for medication reminders whose alarm fires late, such as after the device was powered off.

## Scope

- Trace alarm delivery, date/time changes, reboot rescheduling, and reminder-plan eligibility.
- Choose a clear late-delivery policy that does not produce stale or duplicate notifications.
- Preserve user-entered schedules and never infer dosing instructions from imported text.

## Acceptance criteria

- A reminder alarm delivered late follows the documented policy and does not silently disrupt future scheduled reminders.
- Reminders outside the configured start/end dates or for paused/past entries are not delivered.
- Tests cover late delivery, same-day delivery, and subsequent rescheduling.

## Implementation status

A reminder may be delivered up to 24 hours after its scheduled time when its planned date is still within the configured course dates. Older missed alarms are skipped, and the next eligible reminder is scheduled normally.
