# Source-aware history charts

## Goal

Help users understand when history charts combine records from multiple apps or devices.

## Implementation tasks

- Investigate whether Health Connect aggregate history can reliably retain per-point source attribution for relevant metrics.
- If not, evaluate record-based history queries without changing aggregation semantics silently.
- Design a clear mixed-source and unavailable-attribution presentation; avoid claiming source attribution where it is unknown.
- Test multiple sources, overlapping readings, and missing metadata.

## Acceptance criteria

- Source is shown only when it is known for that data point.
- Existing aggregate charts remain accurately labeled when attribution is unavailable.
