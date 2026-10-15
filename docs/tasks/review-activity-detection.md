# Review activity detection

Investigate reports that multi-kilometer walks are not detected and adjust the activity-detection system if warranted.

## Scope

- Trace the detection pipeline, including location sampling, filtering, thresholds, and lifecycle behavior.
- Reproduce missed walks and determine whether sensitivity or another failure mode is responsible.
- Tune detection with safeguards against false positives and excessive battery use.

## Acceptance criteria

- Walking sessions over several kilometers are detected under documented representative conditions.
- Tests or a repeatable validation procedure cover the detection thresholds and relevant edge cases.
- Any remaining limitations and battery tradeoffs are documented.
