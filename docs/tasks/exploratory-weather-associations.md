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

## Status: completed

The Weather tab compares overlap-unioned sleep duration by local sleep-start date with the mean of at least three distinct modeled temperature samples recorded in the 24 hours before that date's longest sleep session. It uses the last 30 complete local nights and splits matched nights at their median sampled temperature. Results appear only with at least 14 paired nights, at least 50% coverage of recorded-sleep dates, and five or more nights in each temperature group. Otherwise the card reports coverage and why no comparison is shown. The card identifies this as exploratory, keeps the Health Connect and Open-Meteo sources visible in details, and does not infer causation.
