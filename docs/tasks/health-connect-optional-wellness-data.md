# Optional Health Connect wellness summaries

## Assessment and decisions

- **Hydration — go:** Health Connect exposes dated volume records. Show positive logged amounts per local end date and source; do not infer complete intake or compare against a target.
- **Nutrition — go, limited:** Show only positive logged energy, protein, and caffeine values, grouped by local end date and source. Fields absent from a record stay absent; logged totals are not a complete food diary, recommendation, or intake target.
- **Mindfulness — conditional go:** The Health Connect client exposes session duration and a provider feature flag. Offer the permission only when that feature is available; show duration by local start date and source, without titles, notes, or session-type interpretation.
- **Cross-data associations — no-go for now:** Missing hydration, nutrition, or mindfulness entries cannot establish that the behavior did not occur. Do not compare these logs with sleep or context until coverage can be measured well enough to avoid treating incomplete logs as exposure or non-exposure.

Each read is separate, opt-in, on-device, not copied into the app cache, and not uploaded by healthdroido. Rows retain source labels, cover only the last seven completed local dates, and leave dates without positive logged values unreported. Query errors are shown separately from empty results.
