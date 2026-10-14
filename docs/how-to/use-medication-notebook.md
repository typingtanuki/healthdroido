# Use the medication notebook

On Android, open **お薬手帳** and choose **Scan JAHIS medication QR**. Scan every QR part from the same split dataset; parts can be scanned in any order. The app imports only after all parts are received. Repeated scans of an existing dispensing record are ignored. If scanning fails or the app process is closed before all parts are scanned, start the scan again. Unsupported versions and incomplete or malformed data are rejected with a message.

The app currently supports JAHIS Electronic Medication Notebook Data Format **Ver. 2.6** prescription records (`201`) and over-the-counter medicine records (`3`), including OTC-only payloads. Prescription entries retain medicine names, recorded amounts, directions, dispensing dates, and pharmacy names. OTC entries retain names, optional recorded use dates, creator type, and product code; those use dates are not presented as pharmacy dispensing dates. Memo-only payloads are not imported. You can delete individual imported records. Medication data is excluded from Android cloud backup and device transfer.

## Mark current or past use

A dispensing record does not establish whether you still take the medicine. Each imported record starts as **Current use: unconfirmed**. Use **Mark current** or **Mark past** only after checking your situation with your pharmacist or clinician; **Clear status** returns it to unconfirmed. The app does not infer use from dispensing dates or free-text directions.

## Optional reminders

For a record marked current, choose **Set reminder schedule** and enter the course start date, end date, and up to eight daily times in 24-hour `HH:mm` format. These values must come from a schedule you already know; the app does not interpret imported directions or suggest doses. Notifications must be enabled in Android; Android 13 and later also require notification permission. Reminders repeat daily at those local times through the inclusive end date. You can edit, pause/resume, or stop them. Marking a record past or clearing its status pauses its reminders; mark it current and resume to restart them.

Android may delay reminders because alarms are inexact, and delivery depends on notification settings and device behavior. Changing the device time zone reschedules future alarms; rebooting restores them. Force-stopping the app can cancel scheduled alarms until the app is opened again. The app does not track whether a dose was taken, issue catch-up or missed-dose alerts, or give dosing advice. Notifications hide the medicine name on the lock screen; the name is shown in the notification when the device is unlocked.

QR scanning is provided by Google Play services' on-device code scanner and may require its scanner module to download on first use. If the scanner is unavailable, scanning cannot start. The app does not upload scanned QR payloads or parsed medication records.
