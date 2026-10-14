# At-a-glance insights

## Goal

Help users spot a small number of notable comparisons already available in the dashboard.

## Implementation tasks

- Reuse existing calculations and show each metric independently.
- Explain the comparison window, units, and data coverage.
- Avoid adding a composite score, unsupported interpretation, or duplicate metric calculation.

## Acceptance criteria

- Insights are understandable without implying diagnosis, causation, or readiness.
- Insufficient data is reported rather than guessed.

## Status: completed

The Vitals tab now shows HRV, resting-heart-rate, sleep, and workout comparisons together in a full-width summary. Each row reuses its existing calculation and reports the comparison and coverage independently. Missing measurements or permissions remain explicit; no combined score or new thresholds were added.
