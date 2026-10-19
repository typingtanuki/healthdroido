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

## Implementation status

Added chronological per-measurement lists to the blood-pressure and glucose detail views for the selected 7-, 14-, or 30-local-date window. Entries retain timestamps, converted units, and source labels; unrecorded dates remain explicit, and Health Connect's history-access limitation is described. Reads remain on demand from Health Connect and are not copied to local storage.
