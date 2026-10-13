# Personal recovery trends without a synthetic score

A dashboard can compare health measurements with a person's own recent history, but it should not claim to calculate Garmin Body Battery. Body Battery is Garmin's proprietary, device-specific estimate; the Health Connect metrics available to this app are not enough to reproduce it faithfully.

## Useful separate comparisons

Prefer a small set of observed metrics and transparent comparisons over one combined readiness number:

- **HRV:** daily mean RMSSD versus the median of the previous 30 complete days. Show the comparison only when the baseline contains at least seven distinct measured days and the current day has a measurement.
- **Resting heart rate:** latest daily value versus its own recent median, with the same coverage requirement.
- **Sleep:** recent seven-night mean duration compared with the preceding seven-night mean; keep the current recorded-sleep and missing-night rules visible.
- **Exercise:** recent recorded exercise duration, clearly separated from health readings and not treated as a recovery penalty.

These calculations describe personal variation, not whether a person is medically well or ready to train. Do not add fixed population cutoffs, diagnoses, red/green health judgments, or a single composite score. Show the date range, sample coverage, units, and source wherever the app presents a comparison. If there is insufficient history or a permission is absent, explain that rather than estimating a value.

Weather and pressure could later be compared with sleep or HRV as exploratory associations. Those comparisons must describe correlation only, control for missing samples where practical, and never imply that weather caused a health change.

## Current implementation boundary

The app currently exposes RMSSD HRV history, resting heart rate, sleep duration, and exercise records as separate widgets. The comparisons above are design candidates, not implemented features. Future work should add each comparison independently and test its baseline window, sparse-data behavior, and source coverage.
