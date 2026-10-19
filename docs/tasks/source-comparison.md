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

## Implementation status

Direct metric-card details now show the primary reading alongside all other-source records within five minutes, with each source label, exact timestamp, displayed value/unit, and applicable conversion/rounding note. Last-sleep details compare sessions only when both start and end times are within five minutes, retaining full intervals and durations. Rows stay separate; no record is deduplicated, merged, or written back. Unknown metadata is labeled **Unknown source**, and unresolved app labels display the full package name. Aggregate cards/histories and derived body summaries are not included because their source attribution is combined or not one direct record. No source is presented as correct or clinically meaningful.
