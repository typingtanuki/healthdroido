# Personal recovery trends without a synthetic score

A dashboard can compare health measurements with a person's own recent history, but it should not claim to calculate Garmin Body Battery. Body Battery is Garmin's proprietary, device-specific estimate; the Health Connect metrics available to this app are not enough to reproduce it faithfully.

## Useful separate comparisons

Prefer a small set of observed metrics and transparent comparisons over one combined readiness number:

- **HRV:** daily mean RMSSD versus the median of the previous 30 complete days. Show the comparison only when the baseline contains at least seven distinct measured days and the current day has a measurement.
- **Resting heart rate:** latest daily value versus its own recent median, with the same coverage requirement.
- **Sleep:** recent seven-night mean duration compared with the preceding seven-night mean; keep the current recorded-sleep and missing-night rules visible.
- **Exercise:** recent recorded exercise duration, clearly separated from health readings and not treated as a recovery penalty.

These calculations describe personal variation, not whether a person is medically well or ready to train. Do not add fixed population cutoffs, diagnoses, red/green health judgments, or a single composite score. Show the date range, sample coverage, units, and source wherever the app presents a comparison. If there is insufficient history or a permission is absent, explain that rather than estimating a value.

The optional Weather tab comparison pairs local sleep duration with modeled temperatures sampled in the 24 hours before each date's longest sleep session. It uses median-split temperature groups only with minimum paired-night and coverage requirements. This remains an exploratory descriptive association: it does not establish correlation, causation, or a health effect, and it does not combine unlike measures into a score.

## Current implementation

The Vitals tab compares today's daily mean RMSSD HRV and resting heart rate with the median of the previous 30 complete local days. A comparison requires a valid current-day value and at least seven measured baseline days; the widget reports coverage and units, and notes that Health Connect records can combine sources. The Sleep tab compares the mean duration across recorded nights in the latest seven complete local days with the preceding seven-day window, showing recorded-night counts so missing nights are not mistaken for zero-hour sleep.

The Vitals tab also has a full-width **Personal trends** card that surfaces the existing HRV, resting-heart-rate, sleep, and current-local-week workout comparisons. Each row shows its own values and coverage; the card reuses existing calculations and keeps source, complete-window details, and missing-data explanations available in its detail view. Missing permissions, missing current measurements, and sparse history do not create estimates. The rows remain independent and are not combined into a score. These comparisons describe personal variation, not medical status or readiness to train.

The conditional **For review** page appears under **More** only while at least one current review finding exists. It copies the supporting widget values and links back to the source category and detail view. It flags a recent 7-night sleep mean at least 2 hours below the preceding week's mean only when both weeks have at least 5 recorded nights, and an HRV daily mean at least 50% above or below the prior 30-day median only with at least 14 measured baseline days and 3 current-day readings. These are broad informational heuristics, not diagnoses; missing, sparse, hidden, or loading data does not create a finding. Findings are not combined into a score.

The Wellness tab also offers an optional last-30-complete-local-days comparison of screen time and sleep. It pairs UsageStats foreground totals by local date with sleep assigned by the local 06:00 night boundary, then median-splits paired dates into lower- and higher-screen-time groups only when at least 14 dates pair, paired dates cover at least half of the larger record set, and each group has five dates. The reported counts are available records, not proof of full-day Usage access. Missing data is not treated as zero, and the comparison does not imply causation.
