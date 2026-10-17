# Settings refactor

Restructure Settings into focused pages so related controls are easier to find.

## Pages

- **Permissions:** permission access, battery-optimization settings, and opt-in controls for location-based tracking features.
- **Targets:** daily steps target, with room for additional targets later.
- **Widgets:** show/hide dashboard widgets.
- **Tracking:** workout tracking settings and start/stop controls, moved from Detected.

## Acceptance criteria

- Each page contains only its relevant settings and has a clear label.
- Existing settings and persisted values remain intact and accessible.
- Permission and battery guidance continues to reflect actual platform state.

## Implementation status

Settings is divided into Permissions, Targets, Widgets, and Tracking pages. Existing values and permission actions remain available; activity-detection and weather opt-in switches live in Permissions, workout recording controls remain in Tracking, and Movement focuses on activity records. Android permission and notification states are shown with their current access status.
