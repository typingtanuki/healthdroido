# Health history cache

## Goal

Preserve daily Health Connect values locally for exploratory multi-day comparisons without repeatedly rereading old history.

## Behavior

- On the first app-triggered Health Connect refresh of each local date, read supported Journal metrics and replace cached values for today and yesterday. This is opportunistic; it does not start a background job when the app is not used.
- Keep earlier cached dates unchanged; prune records older than 365 local dates.
- Never mark a date synced after a failed read. The database transaction prevents partially written updates.
- Cache daily activity totals, sleep duration, vital summaries and dated readings, dated body measurements, and per-session power/cycling-cadence comparison inputs for currently requested Health Connect metrics. This stores summaries, not every raw record; detailed workout sessions remain on-demand.
- Do not backfill; collection starts on the first daily sync. Older Health Connect corrections beyond the two-day window are not reconciled.
- Exclude the private SQLite database from cloud backup and device transfer.

## Validation

Run `./gradlew :androidApp:assembleDebug :composeApp:desktopTest`.
