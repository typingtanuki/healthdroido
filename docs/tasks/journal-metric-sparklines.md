# Journal metric sparklines

## Goal

Show a compact sparkline beneath each journal metric so the user can see how its value changed during the local calendar day, rather than seeing only a single summary value.

## Scope

- Render sparklines directly under each metric in the date's single flat journal card; keep the current value, units, and tap-to-open detail behavior.
- Use one-hour bins: timestamped measurements for record-based metrics, bounded hourly aggregates for steps, floors, and supported activity-intensity minutes, and hourly session overlap for sleep duration. Plot steps and floors as cumulative daily totals from zero, carrying the last value through missing bins; retain gaps for other metrics.
- Plot each bin's minimum, average, and maximum as three lines in the same gold color; metrics without per-bin spread use the same value for all three.
- Align every point to one local calendar day, including 23- and 25-hour daylight-saving days.
- Preserve missing intervals as gaps; do not interpolate or invent zero readings, and show a sparkline only when at least two hourly bins contain values.
- Keep data local and read only records/aggregates covered by existing permission grants.
- Make the compact trend accessible to assistive technology and avoid labels that imply clinical interpretation.

## Acceptance criteria

- Every journal metric with sufficient within-interval data displays its trend directly below its text.
- Points are in chronological order over the exact local calendar day; DST boundaries are correct.
- Missing time slices remain visible as gaps for non-cumulative metrics; steps and floors carry their cumulative totals through missing bins without dropping.
- Existing permissions, metric summaries, tapping behavior, and journal week boundaries continue to work.
- Tests cover full-day time-slice construction, gaps, ordering, and DST days.
