# Android lifecycle regression tests

Cover the highest-risk lifecycle transitions in Android tracking and medication reminders with focused regression tests.

## Scope

- Test that a weather request from before an opt-in toggle cannot commit after re-enable.
- Test medication reminder delivery gates, including duplicate suppression and notification permission state.
- Reuse existing JVM test infrastructure; avoid adding an Android test dependency for pure decision logic.

## Acceptance criteria

- Tests fail if a pre-opt-out weather request can commit after tracking is re-enabled.
- Tests cover the duplicate-delivery and notification-enabled gates used by reminder recovery and delivery.
- Android service and alarm manager behavior still requires device validation.

## Implementation status

Added focused JVM regression tests for weather opt-in generation invalidation and medication reminder duplicate-delivery/notification gates. These tests cover decision logic, not actual alarm delivery or service restart behavior.
