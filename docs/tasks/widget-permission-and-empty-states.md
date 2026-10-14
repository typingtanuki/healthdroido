# Widget permission and empty states

## Goal

Help users understand whether a widget needs permission, has no records in the selected period, or is unavailable on the current provider.

## Implementation tasks

- Use distinct, plain-language states for permission needed, no data, and unsupported feature/provider.
- Offer a relevant action when available, such as requesting the specific permission.
- Preserve loading and error states and distinguish missing data from a measured zero.

## Acceptance criteria

- Users can tell why a value is absent and what action, if any, can resolve it.
- State messaging does not suggest that no data means a health value is zero or normal.
