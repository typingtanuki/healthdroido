# Use the Wellness tab

The Android **Wellness** tab shows today's screen time, per-app foreground time, and notification-post count. Each metric appears in a dashboard widget.

## Grant optional access

1. Open **Wellness**.
2. Choose **Allow usage access** and enable healthdroido in Android's Usage access settings to see total and per-app screen time.
3. Choose **Allow notification access** and enable healthdroido in Notification access settings to count notification posts.
4. Return to the app; it refreshes the widgets when resumed.

Both grants are optional and can be revoked in Android settings. App usage is read from Android's daily usage statistics. Notification counts begin only after notification access is enabled; earlier notifications are not available.

## Privacy and limits

Usage summaries and per-app durations are read locally from Android and are not uploaded or written to Health Connect. Notification access is used only to count posts per day; healthdroido's own notifications are excluded, and notification text and app names are not stored. Counts are kept on this device for up to 30 days. The notification count can include updates to an existing notification. The iOS build does not provide this tab.
