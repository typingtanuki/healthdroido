# Expandable widget detail

## Goal

Keep dashboard cards compact while making charts and supporting details easier to inspect.

## Implementation tasks

- Make a widget open a larger detail view on tap using the existing metric data.
- Provide readable chart labels, time range, source details, and comparison context where available.
- Preserve an accessible interaction and a clear way to return to the dashboard.
- Avoid additional data reads unless needed for detail beyond currently loaded data.

## Acceptance criteria

- The grid remains scannable and widget details are not truncated in the expanded view.
- Tapping and keyboard/accessibility navigation can reach and dismiss details.
