# Movement activity unification

Rename the Detected tab to Movement and present app-detected activities alongside imported Health Connect and Garmin activities.

## Scope

- Move tracking controls and weather collection settings out of the Detected tab into focused Settings pages.
- Combine imported and detected activity records in the Movement experience without implying that imported records were detected by the app.
- Preserve source, editability, deletion, and deduplication semantics for each record type.

## Acceptance criteria

- Movement clearly distinguishes record source and available actions.
- Imported activities from Health Connect, including Garmin-shared records, appear with locally detected activities.
- Existing tracking controls and weather settings remain accessible in Settings.
- Existing activity data is not lost or duplicated during the UI change.

## Implementation status

The Android tab is now **Movement**. It shows on-device detected/manual activities and Health Connect exercise sessions in separate groups, with imported source, timestamps, duration, and available distance/energy values. Health Connect sessions are read-only; local actions remain limited to on-device records. Imported sessions use the existing activity-history window and are not deduplicated against locally detected activities. Device verification of real Health Connect/Garmin records remains outstanding.
