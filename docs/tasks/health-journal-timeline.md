# Health journal timeline

Add a journal page that presents existing health and activity data as daily cards.

## Scope

- Show one local calendar week at a time, newest date first and older dates farther down the page. Provide navigation to the preceding week; load only the selected seven-day window and its records.
- Give each date a day/month/year heading and one flat list of entries. Assign timestamped data to its local calendar date.
- Show available daily values as compact single-line entries: step, floor, sleep-duration, and supported activity-intensity totals; HRV average; min/average/max heart rate, breathing rate, and blood oxygen with one trailing unit; and average available temperature and pressure plus the latest weather condition. Assign each full sleep session to its local start date, preserving overnight sleep on its start date. Preserve source distinctions and existing opt-in permissions.
- Show recorded Health Connect exercise sessions and local detected or manual activities as concise single-line summaries, without merging sources or implying that detected activity is a Health Connect record.
- Show medication reminder occurrences only when a saved user-entered schedule is active for that date. Do not infer schedules from imported medication directions.
- Fade future dates in the current week and show date headings in gold.
- Omit individual measurements and events that have no data; do not render placeholder "no data" blocks.

## Acceptance criteria

- The page displays only the selected week, in descending date order, and paging backward loads the prior seven local dates without preloading older weeks.
- Each date card contains one line per available metric, with values calculated from that local calendar day and units shown.
- Missing metrics are omitted, not represented by empty-state blocks.
- Activities retain their source and medication entries appear only at scheduled times for eligible dates.
- Health Connect permissions remain category-scoped; denied permissions do not trigger extra reads or misleading values.
- Tests cover week boundaries, full-day hourly bins, daylight-saving days, missing values, and medication schedule inclusion.
