# Recover missed reminders after reboot

Apply the medication reminder's 24-hour late-delivery policy when Android clears alarms during reboot or a date/time change.

## Scope

- On alarm rescheduling, find reminder times from today and yesterday that are still within their configured course dates and no more than 24 hours late.
- Deliver each missed reminder at most once, then schedule the next future alarm.
- Keep paused, past, and out-of-course reminders ineligible.

## Acceptance criteria

- A due reminder missed during reboot is delivered once when rescheduling occurs within 24 hours.
- Repeated boot/time-change/app-start rescheduling does not repeatedly alert for the same scheduled occurrence.
- Future alarms are restored and tests cover due, expired, and out-of-course occurrences.

## Implementation status

Alarm rescheduling checks the previous and current local dates, delivers each eligible occurrence no more than 24 hours late once, and restores the next future alarms. Delivery markers are stored with the locally excluded medication notebook preferences.