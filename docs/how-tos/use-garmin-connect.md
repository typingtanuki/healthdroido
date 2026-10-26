# Use Garmin Connect data

On Android, Garmin Connect can share supported wellness and activity records to Health Connect. healthdroido already reads Health Connect, so Garmin records that arrive there appear in the corresponding dashboard cards; the app does not connect to Garmin Connect directly and does not need Garmin credentials.

## Set up sharing

1. On Android 14 or later, install and sign in to Garmin Connect and sync your Garmin device.
2. In Garmin Connect, enable Health Connect sharing from its settings/integrations. Choose the data categories you want to share.
3. In Android Health Connect, allow Garmin Connect to write those record types.
4. In healthdroido, open each relevant category and grant its read permissions.
5. Sync the Garmin device in Garmin Connect, then refresh/reopen healthdroido to read the imported records.

Garmin Connect sharing is one-way: it writes Garmin data to Health Connect, but does not import Health Connect data back into Garmin Connect. Sync timing and supported record types are controlled by Garmin. The dashboard only displays record types it currently supports and only within its existing query windows (latest-record cards use a rolling 29-day range; sleep and charts have their own windows). Garmin data older than those windows may not appear.

This is an alternative source flowing through Health Connect, not a separate provider in the app. healthdroido currently does not identify or filter records by source; when multiple apps write the same record type, Health Connect may contain records from more than one source.

References: [Garmin: Sharing Your Garmin Connect Data With Health Connect](https://support.garmin.com/en-GB/?faq=JToBEy0jfe6pIygark2Ui5) · [Android: Read data from Health Connect](https://developer.android.com/health-and-fitness/health-connect/read-data)
