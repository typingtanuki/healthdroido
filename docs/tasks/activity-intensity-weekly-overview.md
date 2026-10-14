# Activity and intensity weekly overview

## Goal

Make weekly activity patterns easier to understand by showing daily steps and Health Connect intensity minutes together.

## Implementation tasks

- Reuse existing step aggregates, the locally stored step target, and optional Health Connect intensity-minute data.
- Show the measures as distinct series or aligned daily rows; do not imply they are interchangeable.
- Show days with data and preserve missing values as missing, not zero.
- Handle unavailable intensity support and permission denial using existing app states.
- Add calculation tests and update health-data reference documentation.

## Acceptance criteria

- The selected week, units, step target, and measurement coverage are clear.
- Missing daily intensity data is not rendered as a recorded zero.
- No additional data source or permission is introduced.
