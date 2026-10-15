# Local data corruption recovery

Make locally stored activity and weather history resilient to an invalid JSON entry without hiding or overwriting all valid records.

## Scope

- Inspect JSON decoding and write paths for activity, location, and weather preference data.
- Skip or isolate malformed entries while preserving valid neighboring entries.
- Avoid replacing stored data with an empty value merely because decoding failed; keep privacy and retention behavior unchanged.

## Acceptance criteria

- One malformed item does not hide otherwise valid saved items.
- Reads do not silently turn an unreadable store into an empty store that a later write can overwrite.
- Tests cover malformed array entries and wholly malformed stored JSON.

## Implementation status

Activity and location arrays skip invalid entries. Wholly malformed stored arrays are not overwritten by activity updates, and weather writes preserve the store rather than replacing invalid JSON with an empty array.
