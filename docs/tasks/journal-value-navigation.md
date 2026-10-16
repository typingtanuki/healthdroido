# Journal value details

Let a user open an existing metric's detailed-view popup directly from the health journal without leaving the selected week or navigating to a dashboard tab.

## Scope

- Map each interactive journal metric to its existing dashboard category and stable widget identity.
- Open that widget's existing detail popup in place, including its supporting information and history; do not change the selected tab or journal week.
- Reuse existing metric calculations rather than creating a second copy.
- Values without an available matching detail remain non-interactive.

## Acceptance criteria

- Selecting an interactive journal value opens the matching existing detail popup while the journal tab and selected week remain visible behind it.
- Closing the popup returns to the same journal week and scroll position.
- Values without an existing detail destination remain non-interactive.
- Tests cover metric-to-widget mapping and the in-place popup behavior.
