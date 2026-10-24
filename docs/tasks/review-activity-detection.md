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

## Findings

The Android service previously rejected every fix worse than ±50 m, which excludes many useful but moderately imprecise fixes. It now accepts fixes through ±150 m, while the detector requires each moving pair to exceed the larger of 25 m or the two reported accuracy radii combined. A deterministic test verifies a 3 km walk with five-minute, ±100 m samples and rejects stationary jitter at the same accuracy. Battery intervals are unchanged.

Fixes worse than ±150 m remain ignored; location pairs more than 15 minutes apart and candidate detections with fewer than three connected samples are rejected. Real device reception, provider outages, indoor tracks, and manufacturer background restrictions can still prevent detection. Activity type uses the lower median of valid interval speeds, with Walk below 8.5 km/h and Run below 15 km/h; this reduces single-jump overclassification but intentionally biases ambiguous mixed-pace segments toward Walk. Distance and displayed interval speeds still derive from accepted GPS positions and can remain noisy.
