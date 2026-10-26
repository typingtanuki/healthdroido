# Database schema

The Android app has a private SQLite history cache (`health_history.db`), implemented in `HealthHistoryCache`. Version 1 creates one table:

```sql
CREATE TABLE days (
    date TEXT PRIMARY KEY NOT NULL,
    payload TEXT NOT NULL
)
```

`date` stores the local calendar date as text and uniquely identifies a cached day. `payload` stores the serialized daily summary for that date. The cache prunes dates outside its retention window and is separate from the other app-local preference and JSON stores. Schema upgrades are currently a no-op; update this reference alongside any schema migration.