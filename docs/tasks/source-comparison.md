# Compare health reading sources

Make disagreements between contemporaneous readings easier to review without silently selecting or merging a source.

## Scope

- Identify readings for the same metric that overlap or occur close together and retain each source's identity.
- Show values side by side only where units, timestamps, and data types are meaningfully comparable.
- Reuse existing provenance and near-time overlap detection; do not deduplicate or write records back to Health Connect.

## Acceptance criteria

- Comparisons identify source, timestamp, unit, and any conversion applied.
- Incompatible or ambiguous readings are shown separately rather than combined.
- Missing source metadata is clearly labeled.
- The view does not claim one source is correct or treat differences as medical findings.
