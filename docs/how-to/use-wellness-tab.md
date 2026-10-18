# Use the Wellness tab

The Android **Wellness** tab shows today's total screen time and non-silent notification-post count, one **Top apps today** widget listing up to five apps by foreground time, and weekly screen-time and noisiest-app summaries. When enabled, it also tracks active media sessions (commonly music or podcast players) and shows today's total playback time plus the top creators. Other media apps may also expose active sessions. Creator percentages are each creator's share of playback with available creator metadata; they are listening summaries, not wellness scores. Top-app lists are ordered from most to least time or notification count; weekly summaries cover the last seven calendar days, including today.

## Grant optional access

1. Open **Wellness**.
2. Choose **Allow usage access** and enable healthdroido in Android's Usage access settings to see total and per-app screen time.
3. Choose **Allow notification access** and enable healthdroido in Notification access settings to count non-silent notification posts.
4. Return to the app; it refreshes the widgets when resumed.

Both grants are optional and can be revoked in Android settings. App usage is read from Android's daily usage statistics. Notification counts begin only after notification access is enabled; earlier notifications are not available. Media tracking is off by default and also requires notification access. Turn on **Track active media sessions** in **Settings → Permissions** to start collecting playback durations; disabling it ends the active interval. Clear listening history from Wellness.

## Optional screen-time and sleep comparison

The **Screen time + sleep · exploratory** widget needs Usage access and Health Connect sleep read access. It compares last-30-complete-local-date screen-time totals with sleep assigned by the app's local 06:00 night boundary. It median-splits paired dates into lower- and higher-screen-time groups and summarizes them only when there are at least 14 paired dates, paired coverage is at least half of the larger set of available records, and each group has five dates. The widget shows the paired date range and available-record counts. Missing days are excluded, not interpreted as zero. Android does not expose whether Usage access covered every hour of a day, so coverage counts are returned daily records rather than guaranteed complete-day coverage. The comparison is calculated locally when data refreshes and is descriptive only; it does not show that screen time caused a sleep change.

## Privacy and limits

Usage summaries and per-app durations are read locally from Android and are not uploaded or written to Health Connect. Notification access counts non-silent posts per app and day; healthdroido's own notifications are excluded, and notification text is not stored. Counts already stored by earlier app versions are retained and may include silent posts. When media tracking is enabled, Android active-session state and creator metadata (artist, album artist, author, or display subtitle) are used to accumulate duration; audio and track titles are not collected. Android does not identify every session as music versus video, so some non-music media sessions can be included. Playback with missing creator metadata contributes to total time but not creator summaries. Aggregated listening history stays on-device for up to 30 days, is excluded from backup and device transfer, and can be deleted with **Clear listening history**. Tracking can miss time if Android disconnects or stops the notification-listener service. If multiple media sessions play concurrently, only one reported session is counted. The notification count can include updates to an existing notification. The Linux desktop shell does not provide this tab or phone usage data.
