# Exploratory weather associations

## Goal

Explore whether locally stored weather context varies alongside sleep or activity summaries, without implying weather caused a health change.

## Implementation tasks

- Define a narrowly scoped comparison and minimum sample/coverage requirements before implementation.
- Match samples by timestamp and preserve missing weather or health data.
- Label results as exploratory association; disclose time window, units, and source.
- Keep data local and add tests for sparse and unmatched samples.

## Acceptance criteria

- Insufficient or uneven samples suppress the comparison rather than produce a misleading result.
- No causal, diagnostic, or medical interpretation is presented.
