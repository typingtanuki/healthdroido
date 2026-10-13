# Add heart-rate variability trends

## Goal

Read Health Connect RMSSD heart-rate variability records and display recent values and trends in the Vitals category.

## Scope

- Add a separate optional read permission for `HeartRateVariabilityRmssdRecord`.
- Show the latest value and an appropriately sparse history; preserve timestamp and source information where available.
- Explain that HRV varies by person and measurement conditions; do not diagnose or compare users to population thresholds.

## Acceptance criteria

- Permission grant/denial is independent of existing Vitals permissions.
- The widget handles missing data, sparse sampling, and multiple data sources without implying continuous measurement.
- A chart or summary uses the selected history range and does not treat absent readings as zero.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
