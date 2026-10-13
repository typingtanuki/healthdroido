# Preserve weather data deletion during pending requests

## Goal

Ensure a weather request already in flight cannot restore a sample after the user clears tracking and environmental data.

## Scope

- Coordinate the final generation/enabled check and weather-sample write with the clear operation.
- Keep the existing local-only storage, cancellation generation, and explicit opt-in behavior.
- Add a regression check for stale request generations where practical.

## Acceptance criteria

- A request whose generation is stale or whose collection has been disabled does not write a sample.
- Clearing data and committing a sample cannot interleave so that the sample is recreated after the clear completes.
- Existing weather sampling and clear-data behavior remain unchanged otherwise.

## References

- [Automatic activity tracking and weather collection](../how-to/use-auto-activity-tracking.md)
