# Health journal timeline

Add a journal page that presents existing health and activity data as a dated, time-of-day timeline.

## Scope

- Show one local calendar week at a time, newest date first and older dates farther down the page. Provide navigation to the preceding week; load only the selected seven-day window and its records.
- Give each date a day/month/year heading. Divide each local day into four non-overlapping local-time sections: morning 06:00–12:00, mid-day 12:00–15:00, afternoon 15:00–20:00, and night 20:00–06:00. A date's night section combines its 00:00–06:00 and 20:00–24:00 intervals; derive interval instants from local dates so daylight-saving changes do not shift boundaries.
- Within each section, show available values as compact single-line entries: the latest available weather sample, step and floor totals, and min/average/max heart rate, breathing rate, and blood oxygen. Use the existing units, permissions, and source data. Show weather only when an existing weather sample is available.
- Show recorded Health Connect exercise sessions and local detected or manual activities as concise single-line summaries, without merging sources or implying that detected activity is a Health Connect record.
- Show medication reminder occurrences only when a saved user-entered schedule is active for that date. Do not infer schedules from imported medication directions.
- Omit individual measurements and events that have no data; do not render placeholder "no data" blocks. Keep date headings as navigation anchors, but omit empty time-of-day sections.

## Acceptance criteria

- The page displays only the selected week, in descending date order, and paging backward loads the prior seven local dates without preloading older weeks.
- Each populated time section contains one line per available metric, with values calculated from records in that section and units shown.
- Missing metrics and empty sections are omitted, not represented by empty-state blocks.
- Activities retain their source and medication entries appear only at scheduled times for eligible dates.
- Health Connect permissions remain category-scoped; denied permissions do not trigger extra reads or misleading values.
- Tests cover week boundaries, local-time bucketing, per-section summaries, missing values, and medication schedule inclusion.
