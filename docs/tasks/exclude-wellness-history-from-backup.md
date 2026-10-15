# Exclude wellness history from backup

Keep locally collected notification counts out of Android cloud backups and device transfers, consistent with the app's on-device data policy.

## Scope

- Exclude `wellness_counts.xml` in both legacy backup rules and Android 12+ data extraction rules.
- Keep local Wellness history available on the current device.

## Acceptance criteria

- Notification totals and per-app counts are excluded from cloud backup and device transfer.
- Backup rule configuration remains valid XML.

## Implementation status

`wellness_counts.xml` is excluded from cloud backup and device transfer.