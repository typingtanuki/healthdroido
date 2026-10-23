# Wellness irregular-values review tab

Add a first tab that surfaces copies of widgets needing user review, such as unusually short sleep or HRV outside the user's established range. Hide the tab entirely when there are no review-worthy values.

## Scope

- Reuse existing widgets and their data rather than creating duplicate health calculations.
- Define transparent, conservative review criteria; label findings as informational, not diagnoses.
- Keep the review tab conditional on at least one current finding.

## Acceptance criteria

- Review-worthy values appear together in the first tab and link to their supporting context.
- Normal values do not create alerts; when no findings remain, the tab is absent.
- Missing data is not treated as abnormal, and criteria are tested.

## Implementation status

The Review page is available under More only when a finding exists. It shows copies of flagged widgets with an informational reason and actions to open the source category or detail view. Findings are limited to a recent sleep mean at least 2 hours below the prior week's mean (at least 5/7 recorded nights in each week) and an HRV daily mean at least 50% outside the previous 30-day median (14 measured baseline days and 3 current-day readings). Hidden widgets, missing data, and loading/error states produce no findings. Criteria and conditional visibility are covered by shared tests.
