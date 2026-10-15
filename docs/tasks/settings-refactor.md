# Settings refactor

Restructure Settings into focused pages so related controls are easier to find.

## Pages

- **Permissions:** permissions and battery-optimization settings.
- **Targets:** daily steps target, with room for additional targets later.
- **Widgets:** show/hide dashboard widgets.
- **Tracking:** workout tracking settings and start/stop controls, moved from Detected.
- **Weather:** weather collection settings, moved from Detected.

## Acceptance criteria

- Each page contains only its relevant settings and has a clear label.
- Existing settings and persisted values remain intact and accessible.
- Permission and battery guidance continues to reflect actual platform state.

## Implementation status

Settings is divided into Permissions, Targets, Widgets, Tracking, and Weather pages. Existing values and permissions actions remain available; tracking controls and hourly weather collection settings now live in their respective pages, while Movement focuses on activity records. Android permission and notification states are shown with their current access status. The Android and desktop builds and available tests have been run for this change.
