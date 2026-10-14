# User-entered activity context

## Goal

Evaluate optional notes or perceived-exertion entries linked to an activity, so users can add context absent from recorded metrics.

## Implementation tasks

- Define the smallest useful input and how it links to detected, manual, or Health Connect activities.
- Specify local storage, edit/delete behavior, backup implications, and clear-data behavior before implementation.
- Keep entries optional and avoid treating subjective ratings as clinical measurements.
- Add tests for activity deletion and data clearing if implemented.

## Acceptance criteria

- Data remains on-device unless explicit consent and a clear need justify otherwise.
- Users can understand and remove stored context.
