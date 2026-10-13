# Add workout detail widgets

## Goal

Make exercise sessions more useful by showing session-level details and available workout series metrics.

## Scope

- Expand exercise sessions with a recent-workout list or summary (type, duration, distance, and relevant energy values where records are present).
- Investigate optional speed, power, and cycling-cadence series for workout charts.
- Use Health Connect exercise-route permission only if route display is explicitly included; route data must remain optional and privacy-conscious.
- Do not assume every session includes every metric or that Garmin Connect syncs every record.

## Acceptance criteria

- Session details are grouped by their recorded session and overlapping records are not silently added together.
- Missing workout metrics remain absent rather than being rendered as zero.
- Optional record permissions are scoped and independently revocable.
- Source attribution is retained where Health Connect provides it.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
- [Garmin Health Connect sharing](https://support.garmin.com/lv-LV/?faq=JToBEy0jfe6pIygark2Ui5)
