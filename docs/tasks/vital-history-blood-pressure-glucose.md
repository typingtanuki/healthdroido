# Blood pressure and glucose history

Make existing Health Connect blood-pressure and blood-glucose readings easier to review over time.

## Scope

- Add dated history views using available records, retaining units, timestamps, and source information.
- Show individual measurements and appropriate time-of-day context rather than aggregating incompatible readings into a misleading daily value.
- Keep missing dates distinct from measured zero and avoid diagnostic thresholds or treatment advice.

## Acceptance criteria

- Users can review recent readings in chronological context and see source/units where available.
- Sparse days and missing history remain explicit; no interpolation implies measurements that were not recorded.
- Permission, history-window, and empty states are clear.
- The feature uses existing Health Connect consent and does not persist a duplicate copy of records.
