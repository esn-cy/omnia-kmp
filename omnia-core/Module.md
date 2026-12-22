# Module omnia-core

Core, Compose-free foundation shared across Omnia Kotlin Multiplatform applications.

- **Platform:** Android `ContextProvider` and multiplatform Preferences `DataStore` factory.
- **Network:** Platform Ktor engines (`Android` / `Darwin`), shared `omniaJson`, `PublicHttpClient`,
  and standard `OmniaErrorEnvelope` models.
- **Updates:** Multiplatform `UpdateChecker` (Google Play In-App Updates on Android, App Store
  lookup on iOS) and `UpdateViewModel`.
- **Exceptions:** Common `ConfigurationException`.
