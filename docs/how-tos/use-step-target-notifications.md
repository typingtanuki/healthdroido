# Get a step-target notification

1. In Android, open **More → Settings → Targets and alerts** and set a daily step target.
2. Turn on **Notify me when today's target is reached**.
3. Grant Android notification permission and the requested Health Connect **Steps** and **Background read** access.

healthdroido checks the current local day's Health Connect step aggregate with periodic background work, about every 30 minutes. Android controls when background work runs, so checks and notifications can be delayed; this is not an exact timer. If Health Connect background reads are unsupported, the option is unavailable. The worker checks permissions again before each read, so revoked access prevents further reads. Re-enable access and return to the app to resume scheduling.

At most one notification is posted per local calendar date. It says that the target was reached but does not include the step count. The last-notified date is stored locally, excluded from backup and device transfer, and is not a cached Health Connect record. Disabling the option cancels periodic checks. Android notification settings, channel controls, battery policy, Health Connect sync delays, or force-stop behavior can prevent or delay delivery. The feature is opt-in and does not guarantee that data is fresh or that a notification will arrive at the target crossing.

Android notification channels are grouped under **Progress** in the app's notification settings. Activity and medication alerts are under **Alert**, and the ongoing location-service notification is under **Tracking**.
