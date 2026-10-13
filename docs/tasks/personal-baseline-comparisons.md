# Add personal baseline comparisons

## Goal

Show transparent, separate comparisons of recent HRV, resting heart rate, and sleep with the user's own recent measurements, without combining them into a readiness score.

## Scope

- Use the approved Health Connect records already read by the app; preserve source, date range, units, and sample coverage.
- Compare daily mean HRV and daily resting heart rate to the median of the previous 30 complete local days. Show a comparison only when the current value exists and at least seven distinct baseline days are measured.
- Compare the latest seven-night mean sleep duration with the preceding seven-night mean, retaining missing-night semantics.
- Show each metric separately and explain the baseline/window; absent permissions or insufficient history must not produce a score or inferred value.
- Do not reproduce Garmin Body Battery, add diagnostic thresholds, or imply weather causes health changes.

## Acceptance criteria

- Each comparison has tested behavior for missing permission, sparse baseline, missing current value, zero/invalid data, and complete history.
- Users can identify underlying measurements, source, units, baseline window, and sample count.
- No composite readiness score or medical recommendation is shown.

## References

- [Recovery-trend design rationale](../explanation/recovery-insights.md)
- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
