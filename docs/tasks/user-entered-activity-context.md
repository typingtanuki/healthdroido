# User-entered activity context

## Goal

Let users add optional notes to locally detected or manually entered activities.

## Implementation decisions

- Use one free-text note, up to 500 characters; do not add a subjective score or medical interpretation.
- Keep notes in the existing on-device activity record. Editing clears or changes the note; deleting an activity or clearing tracking data removes it with the record.
- Do not link notes to Health Connect workouts, where association would be ambiguous.
- Exclude the existing location/activity preferences file from cloud backup and device transfer.

## Status: completed

The Detected tab displays notes and the existing activity editor supports adding, changing, or clearing them. A boundary test verifies the note-length limit; existing delete and clear flows remove the containing activity records.
