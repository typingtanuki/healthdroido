# Personal trend summary

## Goal

Bring existing personal comparisons for HRV, resting heart rate, sleep, and exercise into a concise weekly overview without producing a composite readiness score.

## Implementation tasks

- Reuse documented personal baselines and sleep comparisons rather than duplicate calculations.
- Show each metric independently with its window, units, source caveat, and sample coverage.
- Keep exercise duration separate from health readings; distinguish missing data from zero.
- Test sparse and permission-limited inputs and update recovery-insights documentation.

## Acceptance criteria

- No opaque score, diagnosis, fixed population threshold, or red/green health judgment is introduced.
- Each comparison can be understood independently and insufficient data is explicit.
