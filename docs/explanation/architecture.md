# Architecture direction

The application is structured as a Compose Multiplatform UI with platform source sets for Android and iOS. Shared UI belongs in `commonMain`; APIs that only exist on one platform belong behind platform-specific implementations.

The product goal is to read Android Health Connect data and import third-party provider data into Health Connect. These integrations are intentionally not part of this bootstrap: permissions, user consent, provider authentication, data mapping, deduplication, and background synchronization need explicit design before implementation. Health data is sensitive, so future work should request only necessary access and handle it securely.
