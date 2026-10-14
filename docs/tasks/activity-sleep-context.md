# Activity-to-sleep context

## Goal

Let users see recorded exercise duration alongside the following sleep period as descriptive context, not as a claim that exercise caused a sleep change.

## Implementation tasks

- Align workout sessions and sleep sessions by local date and time window.
- Keep Health Connect workouts distinct from locally detected activities unless a reliable deduplication rule is established.
- Show missing records distinctly from zero duration and document the alignment rule.
- Test overnight sleep and workouts near local date boundaries.

## Acceptance criteria

- The display identifies the dates and source data used.
- It does not claim causality or score recovery.
