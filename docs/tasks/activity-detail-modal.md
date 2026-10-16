# Activity detail modal

Open a detailed modal when the user selects an activity in the activity tracker.

## Scope

- Show the activity summary and available time-series graphs, including speed and altitude where the underlying records contain those samples.
- Preserve source labels and distinguish Health Connect workouts from locally detected or manual activities. Do not imply that unavailable samples are zero or invent a route.
- Keep activity samples on-device. If historical graphs need data beyond the existing location buffer, define and document the minimum per-activity sample retention; the existing clear-tracking-data action must remove it.
- Do not request additional Health Connect permissions or display precise routes as part of this change.

## Acceptance criteria

- Selecting either a local activity or an imported workout opens the modal for that item; closing it returns to the same tracker position.
- Speed and altitude graphs appear only when matching samples exist and show time, units, and source where known.
- Missing series are omitted rather than shown as empty graphs or zero values.
- Historical local activity details remain available under the documented retention policy and are deleted by the existing clear-data action.
- Tests cover graph point preparation, missing series, and activity source distinctions.

## Implementation status

Movement entries have a Details action. Local detected activities store timestamped speed estimates and available altitude values without saving additional GPS coordinates; those samples are retained with the activity until it is deleted or tracking data is cleared. Imported Health Connect workouts show their available summary; time-series graphs are omitted because those records currently provide no graph samples.
