# Activity detection performance

Reduce repeated work in automatic activity detection during long passive-tracking and workout sessions without changing detection results.

## Scope

- Measure the current detection path at the maximum retained 24-hour sample count.
- Avoid reprocessing old samples when new samples arrive, while preserving pause, handled-point, and segment-boundary behavior.
- Keep the existing sample-retention and battery tradeoffs unless measurements show they are insufficient.

## Acceptance criteria

- Detection work for a new location sample does not repeatedly scan the entire retained history.
- Existing detection behavior is preserved for representative tracks, pauses, and already-handled points.
- A test covers incremental detection and results are compared with the current full-buffer behavior.

## Implementation status

Workout location callbacks throttle full-buffer detection to at most once every five minutes, while the hourly check remains as a fallback. Detection grouping and handled-point marking avoid repeated nested scans.
