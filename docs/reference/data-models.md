# Data models

The app works with Health Connect records, Android-local activity and wellness records, medication notebook imports, journal context, and cached daily history. Data is kept local unless explicitly read from a connected Android provider; Health Connect data access is Android-only. The journal history cache uses SQLite. Details of supported health measures and calculations are in [Health data and calculations](health-data.md).

This page is a high-level inventory, not a serialized schema. No API schema is applicable: the project does not expose a network API.