# Sleep timing regularity

## Goal

Summarize bedtime and wake-time variation across nights with recorded sleep.

## Implementation tasks

- Define which session boundaries represent bedtime and wake time, accounting for overnight sessions and multiple sessions per local night.
- Calculate variation only across recorded nights and state the count and window.
- Do not treat absent nights as zero or label variation as a health diagnosis.
- Add tests for midnight crossings, missing nights, and multiple sessions.

## Acceptance criteria

- The calculation's boundary and aggregation rules are documented and visible.
- Sparse data produces an explicit unavailable state.
