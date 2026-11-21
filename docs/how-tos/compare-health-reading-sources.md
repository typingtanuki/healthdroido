# Review nearby health readings from different sources

1. Open a direct metric card, such as **Weight**, **Blood pressure**, or **Heart rate**, and open its details.
2. If Health Connect has a reading of the same record type from another source within five minutes, scroll the **Nearby readings** strip horizontally to compare values, timestamps, and source labels.
3. For **Last sleep**, comparable sessions must have both start and end times within five minutes. The displayed value is each session's duration.

Each value uses the card's displayed unit. A conversion/rounding note appears where the card converts the Health Connect quantity. If Android cannot resolve an installed app label, the source package is shown; absent provenance is **Unknown source**. These are separate records, not deduplicated or merged. Their difference does not establish which source is correct or indicate a medical problem.

This is a near-neighbor reading comparison, not an aggregated history. Weight history retains each dated reading and overlays a rolling seven-local-day median for one exact source at a time; its 90-day change uses only the latest source. Body-fat and lean-mass bars omit dates with mixed sources, and the VO₂ max chart uses only the latest record's method. BP, glucose, and temperature history rows include recorded posture/site, specimen/meal relation, and site respectively; context that Health Connect does not supply is shown as not recorded.

