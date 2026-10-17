# Screen-time and sleep comparison

Offer an optional descriptive comparison between locally collected screen-time summaries and Health Connect sleep records.

## Scope

- Align screen-time data and sleep by explicit local-date/night rules.
- Require adequate paired coverage and show paired-day counts, date range, and missing-data reasons.
- Keep the comparison optional and on-device; do not upload app-usage history.
- Avoid causal language or a combined wellness score.

## Acceptance criteria

- Permission denial and missing usage/sleep data are not treated as zero.
- Comparisons are hidden or labeled insufficient when paired coverage is too low.
- Users can disable usage access and clear retained data through Android settings/app controls.
- The UI explains that observational differences do not show that screen time caused a sleep change.
