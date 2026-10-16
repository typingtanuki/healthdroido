# Settings tab swipe navigation

Allow horizontal swipes to move between the Settings subpages, alongside the existing tab controls.

## Scope

- Support left/right swipes between the currently available Settings pages in their displayed order.
- Keep the selected page and its existing controls in sync with tapping a page tab.
- Respect the first and last page boundaries and avoid intercepting vertical scrolling or text-field gestures.

## Acceptance criteria

- A left/right swipe selects the adjacent Settings page; tapping its tab selects the same page.
- Swiping beyond either end does not wrap to another page.
- Vertical scroll gestures and interactions inside settings controls continue to work.
- Tests cover adjacent-page navigation, edge behavior, and tab/swipe state synchronization.

## Implementation status

Settings content now handles left/right swipes between adjacent settings pages. The main dashboard swipe handler is disabled while Settings is active, and tab chips remain synchronized with the selected page.
