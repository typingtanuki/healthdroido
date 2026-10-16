# Journal metric sparklines

## Goal

Show a compact sparkline beneath each journal metric so the user can see how its value changed during that metric's day-part interval, rather than seeing only a single summary value.

## Scope

- Render sparklines directly under the metric text in the existing journal section; keep the current value, units, tap-to-open detail behavior, and section ordering.
- Use one-hour bins: timestamped measurements for record-based metrics, bounded hourly aggregates for steps, floors, and supported activity-intensity minutes, and hourly session overlap for sleep duration.
- Plot each bin's minimum, average, and maximum as three lines in the same gold color; metrics without per-bin spread use the same value for all three.
- Align every point to the metric's actual local day-part interval, including the 20:00–06:00 overnight Night interval and daylight-saving transitions.
- Preserve missing intervals as gaps; do not interpolate or invent zero readings, and show a sparkline only when at least two hourly bins contain values.
- Keep data local and read only records/aggregates covered by existing permission grants.
- Make the compact trend accessible to assistive technology and avoid labels that imply clinical interpretation.

## Acceptance criteria

- Every journal metric with sufficient within-interval data displays its trend directly below its text.
- Points are in chronological order over the exact section interval; overnight and DST boundaries are correct.
- Missing time slices remain visible as gaps and missing records do not become zero-valued points.
- Existing permissions, metric summaries, tapping behavior, and journal week boundaries continue to work.
- Tests cover time-slice construction, gaps, ordering, and overnight/DST intervals.
