# Avoid double-counting overlapping sleep sessions

## Goal

Keep sleep duration totals and personal sleep comparisons accurate when Health Connect contains overlapping sessions from the same or different sources.

## Scope

- Assign each session to its existing local start date.
- Count the union of session time intervals for each date, not the sum of overlapping intervals.
- Apply the same calculation to the sleep history chart/average and the seven-night baseline comparison.
- Preserve recorded-night semantics: a date with no session remains missing, not zero sleep.

## Acceptance criteria

- Exact duplicates, partially overlapping sessions, nested sessions, adjacent sessions, and non-overlapping sessions have tested union durations.
- Sleep chart and baseline use the same interval-union calculation.
- Missing nights remain excluded from means.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
- [Personal recovery-trend rationale](../explanation/recovery-insights.md)
