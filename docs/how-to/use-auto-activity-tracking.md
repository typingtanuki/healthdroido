# Use automatic activity tracking

On Android, ensure system Location is enabled, then open the **Detected** tab and choose **Start background tracking**. Grant location access when prompted. If Location was off, the app opens system Location settings; return to the tab and start tracking again. Tracking runs as a visible location foreground service with an ongoing notification; use the tab's stop button to turn it off. Android 13+ also asks for notification permission so the app can show an alert such as “Activity Walk detected” when a detection is registered. The ongoing tracking notification is required by Android and is separate from activity alerts.

The service can continue after the app leaves the foreground without granting all-the-time location access or exempting the app from Android's battery optimizations. If a device manufacturer still restricts tracking, open **App and battery settings** in the Detected tab and set the app's battery usage to **Unrestricted** (wording varies by device).

The app requests location updates about every five minutes, keeps a rolling 24-hour location buffer on-device, and checks it hourly. The Detected tab shows whether tracking is active and the time/accuracy of the latest accepted location fix. Use **Clear saved location and activity data** to stop tracking and permanently delete the buffer, latest-fix details, and all saved activities.

The app proposes a walk, run, or cycle after movement appears to stop for at least 30 minutes. Each saved activity shows start/end time, duration, distance, and estimated ascent when GPS altitude is available. Elevation is approximate (positive altitude changes under 3 m are ignored); no route map is shown because five-minute sampling is too coarse for a dependable route. Proposals are stored locally and are not written to Health Connect. Confirm a proposal, edit its type, dismiss it (or restore it), or permanently delete it. Stopping tracking does not delete saved activities; uninstalling the app clears this local data.

Detection is heuristic: it groups GPS samples at least 25 m apart, requires at least 300 m and 10 minutes of movement, and estimates type from average speed. GPS gaps, poor accuracy, indoor use, and transport can cause missed or incorrect detections. This is not a validated exercise or medical measurement.

Location access is optional. The app does not upload location or activity data. Android may require the user to re-enable tracking after force-stop, reboot, permission revocation, or battery-management restrictions.
