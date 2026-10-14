# Use the medication notebook

On Android, open **お薬手帳** and choose **Scan JAHIS medication QR**. Scan each QR part from the same split dataset; parts can be scanned in any order, and the app imports only after it has all parts. Repeated scans of the same dispensing record are ignored. Unsupported versions and incomplete or malformed data are rejected with a message.

The first increment supports JAHIS Electronic Medication Notebook Data Format **Ver. 2.6** prescription records (`201`). OTC-only and memo-only payloads are not yet imported. It stores parsed medicine names, recorded amounts, directions, dispensing dates, and pharmacy names locally. You can delete individual imported records. Medication data is excluded from Android cloud backup and device transfer.

These are dispensing-history records, not confirmation of what you currently take. The app does not infer current use, recommend doses, or create reminders from the scanned free-text directions. Review medication information with a pharmacist or clinician before acting on it. QR scanning is provided by Google Play services' on-device code scanner and may require its scanner module to download on first use.

The app does not upload scanned QR payloads or parsed medication records. The scanner itself requires Google Play services; if unavailable, scanning cannot start. Only JAHIS 2.6 is currently supported.
