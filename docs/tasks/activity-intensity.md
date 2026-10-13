# Add activity-intensity summaries

## Goal

Show daily and weekly moderate/vigorous activity duration or intensity minutes from Health Connect, where records are available.

## Scope

- Read `ActivityIntensityRecord` with a separate, optional Health Connect permission.
- Show available totals and history; distinguish missing records from zero activity.
- Check the Health Connect feature-availability flag before querying and explain when unsupported.
- Avoid presenting the summary as medical advice or a fitness prescription.

## Acceptance criteria

- Users can grant or deny activity-intensity access without blocking other dashboard categories.
- Daily and selectable-range summaries use Health Connect aggregation where supported.
- Unsupported feature, denied permission, and no-data states are distinct.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
