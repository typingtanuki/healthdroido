# Explore personal recovery and derived trends

## Goal

Offer transparent, personal-baseline trends from existing dashboard data rather than attempting to reproduce Garmin's proprietary Body Battery score.

## Candidate inputs and summaries

- HRV (once available), resting heart rate, sleep duration/stages, and recent exercise duration can support a simple recovery-context view.
- Existing step, exercise, and sleep records can support activity consistency, sleep regularity, and rolling trend summaries.
- Clearly separate observed records from calculated summaries and show which inputs are missing.

## Constraints

- Garmin Body Battery is a proprietary, device-specific estimate; the app cannot claim to calculate or reproduce Garmin's score from Health Connect data.
- Any locally calculated recovery indicator is an unvalidated wellness summary, not a readiness diagnosis or medical recommendation.
- Use personal baselines only after enough history is available; do not invent a score when inputs are sparse.
- Weather correlation is a future exploration and must not be presented as causal evidence.

## Acceptance criteria

- A follow-up design identifies one or more explainable calculations, the required history, and failure/empty states before implementation.
- Users can see the source metrics and calculation window behind every summary.
- No single numeric "Body Battery" clone or medical claim is introduced.

## References

- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
