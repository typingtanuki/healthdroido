# Weekly workout frequency and duration

## Goal

Summarize recorded workout session count and duration by week.

## Implementation tasks

- Use Health Connect exercise sessions and define local-week boundaries.
- Keep recorded sessions distinct from detected activities unless a reliable deduplication method is available.
- Show session coverage and distinguish no records from permission or provider limitations.
- Test week boundaries, overlapping sessions, and incomplete sessions.

## Acceptance criteria

- Sessions are not double-counted across sources.
- The summary states its source and time window and does not imply a training prescription.
