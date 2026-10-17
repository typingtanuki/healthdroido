# Reject stale weather samples after setting changes

Prevent an in-flight weather request from writing a sample after the user changes the weather collection setting.

## Scope

- Invalidate in-flight requests whenever the weather opt-in setting changes.
- Keep clear-data behavior and existing request-generation checks intact.

## Acceptance criteria

- A request started before an off/on toggle cannot persist its result afterward.
- Requests from the current enabled generation can still save.
- Tests cover opt-out, re-enable, and clear-data invalidation.

## Implementation status

Every weather setting change now advances the data generation, so requests from before an off/on transition cannot write afterward. Clearing data uses the same generation increment.
