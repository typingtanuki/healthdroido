# Scale weather trend charts to their data

## Goal

Make the Weather tab's 24-hour temperature and pressure charts show meaningful changes for both negative temperatures and high-baseline pressure measurements.

## Scope

- Keep the existing zero-baseline chart behavior for health/activity metrics.
- Use a data-relative range for weather histories so below-zero Celsius values remain visible and small hPa changes can be seen.
- Preserve units, time window, and sample gaps.

## Acceptance criteria

- Negative temperatures render as measured values instead of empty bars.
- Pressure values around 1,000 hPa show visible relative variation rather than nearly identical full-height bars.
- Flat data, missing samples, and empty histories render without invalid chart geometry.
- Existing zero-baseline and steps-target chart behavior is unchanged.

## References

- [Weather collection how-to](../how-to/use-auto-activity-tracking.md)
