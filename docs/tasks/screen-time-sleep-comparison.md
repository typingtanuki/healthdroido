# Screen-time and sleep comparison

Offer an optional descriptive comparison between locally collected screen-time summaries and Health Connect sleep records.

## Scope

- Align screen-time data and sleep by explicit local-date/night rules.
- Require at least 14 paired dates, 50% coverage of the larger available dataset, and at least 5 dates in each median screen-time group; show paired counts, date range, and missing-data reasons.
- Keep the comparison optional and on-device; do not upload app-usage history.
- Avoid causal language or a combined wellness score.

## Acceptance criteria

- Permission denial and missing usage/sleep data are not treated as zero.
- Comparisons are hidden or labeled insufficient when paired coverage is too low; days without returned UsageStats or sleep records are not treated as zero.
- Users can disable usage access and clear retained data through Android settings/app controls.
- The UI explains that observational differences do not show that screen time caused a sleep change.

## Implementation status

Added an exploratory Wellness widget comparing lower- and higher-screen-time day groups over the last 30 complete local dates. It pairs daily UsageStats totals with sleep assigned by the existing 06:00 local-night rule, median-splits paired dates by screen time, and requires 14 paired days, 50% coverage of the larger available set, and 5 days per group. It reports source and sample counts; missing days are not interpreted as zero. Android does not expose whether Usage access covered an entire day, so counts describe returned records, not guaranteed full-day coverage.
