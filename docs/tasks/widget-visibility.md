# Add widget visibility controls

## Goal

Let users choose which widgets appear and hide all widgets with no data in one action.

## Scope

- Add per-widget show/hide controls in Settings and persist choices locally.
- Add a single action to hide all widgets currently lacking data; retain widgets that show a valid zero or a calculated result.
- Provide an easy way to restore hidden widgets and keep permission prompts separate from visibility.

## Acceptance criteria

- Visibility choices survive app restarts and do not change stored health data or permissions.
- The hide-empty action does not hide widgets that have valid zero values, pending permissions, or loading/error states as though they were empty.
- Users can restore all widgets or individually re-enable them.
