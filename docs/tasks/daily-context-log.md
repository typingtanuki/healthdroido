# Daily context log for health trends

Let users record optional daily context that may help them interpret their existing health trends.

## Scope

- Support a small set of user-entered factors (for example illness, stress, caffeine, alcohol, or unusual routine) and an optional note.
- Keep entries on-device, editable, and deletable; do not infer context from sensors or medication schedules.
- Explore descriptive comparisons with existing sleep, HRV, or activity data only when paired coverage is adequate.

## Acceptance criteria

- Users can add, edit, and delete dated context without granting new system permissions.
- Missing context is distinct from a negative response or zero.
- Any comparison shows its date range and sample counts and does not imply causation or diagnosis.
- Context stays local by default and is included in clear-data controls as documented.

## Implementation status

Added an Android-only Journal editor for illness, stress, caffeine, alcohol, unusual routine, and a 500-character note. Each factor stores nullable Yes/No answers, so Not recorded remains distinct from No. Entries are stored locally, excluded from cloud backup and device transfer, can be edited or deleted per date, and have a confirmed clear-all action. No system permissions are added, and no context is inferred. This version displays entries alongside same-date journal data but does not calculate cross-day context-versus-health comparisons or imply causation.
