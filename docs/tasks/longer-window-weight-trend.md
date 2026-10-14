# Longer-window weight trend

## Goal

Help users review weight change over a longer interval while respecting sparse measurements.

## Implementation tasks

- Plot actual measurement timestamps and values; do not interpolate or fill unmeasured dates.
- Choose and label a useful longer interval and calculate change only when distinct readings support it.
- Preserve source context where available and show inadequate-data states.
- Test sparse, same-timestamp, and irregularly spaced measurements.

## Acceptance criteria

- Missing days are visually distinct from measured values.
- The displayed interval and calculation are documented; no health target is implied.

## Status: completed

The Body tab's **Weight change · 90d** widget plots each valid Health Connect weight record as a point at its actual timestamp, with no connecting line or filled dates. It reports newest minus oldest weight only when at least two distinct timestamps are available, shows all measured timestamps and source labels in its details, and explains when history is too sparse. No weight target is shown.
