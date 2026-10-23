# Morning overview

Provide a concise start-of-day view combining the previous night's sleep and overnight vital readings, plus today's weather when collection is enabled.

## Scope

- Summarize the latest completed local sleep night and clearly show recorded stages or missing data when available.
- Show hourly heart rate, HRV, oxygen saturation, and respiratory-rate readings from the previous local night (18:00–06:00) as journal-style sparklines; do not substitute the latest daytime measurement.
- Show today's weather only when recent collected data is available and weather collection is enabled.
- Reuse existing calculations and make the view useful when permissions or data are missing.

## Acceptance criteria

- Sleep is assigned using the existing local-night rules and missing sleep is not represented as zero.
- Health readings retain units, timestamps/source where available, and are not described as a diagnosis.
- Weather is labeled as modeled/device-measured and stale or unavailable samples are explained.
- The overview stays useful without optional permissions and avoids duplicate metric calculations.

## Implementation status

The Android Morning view in Overview shows the latest recorded sleep and weather, plus journal-style hourly sparklines for previous-local-night heart rate, HRV, oxygen saturation, and respiratory rate. It omits the latest daytime reading and shows permission or missing-data states without combining readings into a score.
