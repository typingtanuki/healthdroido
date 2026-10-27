# Widget design decisions

Use these conventions as the starting point when adding or changing Android dashboard widgets. They keep card hierarchy predictable and make new metrics fit the existing dashboard without inventing another layout.

## Card size and header

- Use a square card for a standalone widget. Reserve full-width cards for visualizations or lists whose horizontal layout genuinely needs the space; a value-only card is not a reason to use a wide card.
- Put the title at the top of every card on one line. Truncate an overlong title rather than wrapping it.
- Put the information control at the top right. It opens the widget's detail popup and needs an accessible label.

## Value and visualization hierarchy

Choose the content layout from the kind of information the card presents:

- **Value only:** center the current value in the card.
- **Histogram, chart, or list/table:** put the value immediately below the title; use the remaining card area for the visualization or rows.
- **Arc meter:** put the value at the bottom center of the meter view, inside the open center of the arc.
- **Ring meter:** center the value inside the ring.

Do not use supporting comments, explanations, source attribution, goals, or review reasons as filler on the card face. Put those details in the information popup so the primary value or visualization remains legible.

## Meters

Use a meter when the shape communicates the measure: an arc for a gauge-like bounded measure and a ring for a part-of-whole duration. Keep the value visually tied to the meter; arc values sit bottom-center, while ring values sit at the ring center. Retain an accessible description and leave detailed interpretation in the information popup. Do not substitute a meter for a chart when users need to compare a sequence over time.

When a ring compares multiple durations, draw their colored arcs consecutively on the same ring, each scaled to the shared time window. Arc order is visual grouping, not a claim that intervals were sequential or non-overlapping; if their total exceeds one full window, stop at the ring's end and keep exact durations in the details.

## Duration text

Use the shared `formatDurationSeconds`, `formatDurationMinutes`, and `formatDurationHours` helpers in `DurationFormatting.kt` rather than formatting a duration inline:

- Durations under one hour use minutes and seconds, such as `28m 5s`.
- Durations of one hour or more use hours and minutes, such as `7h 30m`.
- Keep both units, including a zero remainder (`1h 0m`, `4m 0s`), so duration displays follow one rule.
- Convert fractional hours into a duration before displaying them; do not show decimal hours such as `7.5h`.

These rules apply to widget values and supporting/detail text, including session, sleep, screen-time, and countdown durations. Decimal formatting remains appropriate for non-duration measurements when their metric calls for it.
