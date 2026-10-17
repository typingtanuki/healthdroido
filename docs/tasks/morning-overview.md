# Morning overview

Provide a concise start-of-day view combining the previous night's sleep, currently available personal health readings, and today's weather when collection is enabled.

## Scope

- Summarize the latest completed local sleep night and clearly show recorded stages or missing data when available.
- Present current-day readings as separate measurements with source, freshness, and coverage; do not invent a single body-state or readiness score.
- Show today's weather only when recent collected data is available and weather collection is enabled.
- Reuse existing calculations and make the view useful when permissions or data are missing.

## Acceptance criteria

- Sleep is assigned using the existing local-night rules and missing sleep is not represented as zero.
- Health readings retain units, timestamps/source where available, and are not described as a diagnosis.
- Weather is labeled as modeled/device-measured and stale or unavailable samples are explained.
- The overview stays useful without optional permissions and avoids duplicate metric calculations.

## Implementation status

Added an Android Morning tab that reuses the existing latest-sleep, vital, weight, and current-weather widgets. Each displayed value retains its existing source/time context, links to its existing detail popup, and shows loading, permission, or missing-data states without combining readings into a score.
