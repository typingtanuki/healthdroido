# Monitor enabled and audible alarms

Investigate whether Android can reliably report the user's enabled alarms and whether each is configured to sound, then expose only the supported information.

## Scope

- Research supported Android APIs and their limits for alarms created by the system Clock and other apps.
- Do not inspect other apps' private storage, bypass platform protections, or record microphone audio.
- If only the next alarm or incomplete metadata is available, show that limitation or keep the feature as a feasibility result rather than claiming a complete alarm list.
- Define opt-in behavior, refresh timing, and local-data handling before implementation.

## Findings (2026-10-20)

- `AlarmManager.getNextAlarmClock()` is available from API 21 and returns only the next alarm-clock event submitted through `setAlarmClock()`, or `null`. It does not enumerate every alarm in Clock or other apps.
- `AlarmClockInfo` exposes the trigger time and a `PendingIntent` to show or edit the alarm in its scheduling app. It does not expose the alarm's enabled/recurrence state, ringtone, vibration settings, or whether it will sound audibly.
- `ACTION_NEXT_ALARM_CLOCK_CHANGED` is a system-protected broadcast delivered to registered receivers when the next alarm changes. It is a refresh signal, not a list of alarm details.
- The public API therefore cannot support a complete alarm monitor or reliable enabled/audible labels. No private storage inspection, audio recording, or new permission is justified.

## Feasibility decision

A complete enabled/audible alarm monitor is not possible with this API. The Tonight overview implements only a partial **time until next reported alarm** display using the platform-reported trigger time. It refreshes on app resume, when Tonight is selected in Overview, and while the started activity is registered for the change broadcast. The timestamp remains in memory only; no alarm permission, private app storage, or audio access is used. The UI explicitly says this is not a sleep prediction and does not establish that the alarm will sound.

## Sources

- [AlarmManager API](https://developer.android.com/reference/android/app/AlarmManager#getNextAlarmClock())
- [AlarmClockInfo API](https://developer.android.com/reference/android/app/AlarmManager.AlarmClockInfo)
- [Android alarm and broadcast API reference](https://developer.android.com/reference/android/app/AlarmManager#ACTION_NEXT_ALARM_CLOCK_CHANGED)

## Acceptance criteria

- A task outcome documents which alarm details are reliably available across supported Android versions.
- Enabled state and audible/silent status are never inferred when the platform does not expose them.
- The Tonight time window is labeled as partial data and never implies enabled or audible status.
