# Settings permission consolidation

Bring permission status and permission-request actions together in the Permissions settings page, and reduce sparse settings pages.

## Scope

- Inventory permission status and request actions for Health Connect categories, location access used by tracking and weather, Wellness access, notifications, camera, and other optional features.
- Put permission status and the action that opens or requests that permission in Permissions, while keeping each permission opt-in and requested only when needed. Keep the weather-collection switch as a feature setting, not a permission.
- Keep feature controls with their related settings when useful; merge or remove pages that would otherwise contain only a permission link or a small number of unrelated controls.
- Preserve existing preferences and ensure every moved control remains reachable.

## Acceptance criteria

- Users can find all permission statuses and permission actions in one Permissions page, including the shared location permission used by tracking and weather.
- The app does not request a permission merely because the user opened Permissions.
- Feature controls remain clearly grouped, with no mostly empty Tracking or Weather page left solely to host permission actions.
- Existing settings values and permission flows continue to work on Android and the desktop shell remains usable.
- Tests cover page availability and permission/action placement.

## Implementation status

Permissions now reports and requests location and camera access from a dedicated Settings page alongside Health Connect, Wellness, and notification access. Tracking and Weather retain their actual feature controls rather than permission-only pages.
