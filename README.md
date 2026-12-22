<!--suppress HtmlDeprecatedAttribute -->
<h1 align="center">
    <img src="./assets/images/logo.svg" width="200" alt="Omnia KMP Library Logo"/><br>
    Omnia KMP Library
</h1>

**Omnia KMP Library** is a modular Kotlin Multiplatform and Compose Multiplatform library built for
ESN Cyprus mobile apps.

It provides shared Android and iOS building blocks — platform storage, Ktor networking, OAuth 2.0 +
PKCE authentication, a Material 3 UI design system, in-app update checking, and live barcode/QR
scanning — so applications can focus on domain features instead of repeating infrastructure.

## Modules

Each module is published independently in lockstep under `org.esncy.omnia.library` so apps only pull
in what they need:

* **Core (`omnia-core`)**: Compose-free foundation providing platform Preferences DataStore, Ktor
  base HTTP client (`PublicHttpClient`) with JSON serialization, standard `OmniaApiError` envelopes,
  `ConfigurationException`, and cross-platform in-app update checking (Google Play In-App Updates on
  Android, App Store lookup on iOS).
* **Auth (`omnia-auth`)**: OAuth 2.0 Authorization Code + PKCE (`S256`) using native platform
  cryptography (`SecureRandom`/`SHA-256` on Android, `SecRandomCopyBytes`/`CC_SHA256` on iOS),
  `OAuthClient`, `TokenViewModel`, browser-based `AuthLauncher` (Chrome Custom Tabs /
  `ASWebAuthenticationSession`), and an auto-refreshing `AuthenticatedHttpClient`.
* **UI (`omnia-ui`)**: Material 3 Compose Multiplatform design system featuring `OmniaAppTheme`
  (light/dark + standard/medium/high contrast, Lato & Kelson Sans typography),
  `OmniaNavigationRail`, `AccountRailItem`, `StepProgressIndicator`, `StatusIcons`, `StatusRows`,
  `DropdownSelector`, `TextToggle`, `QRCodeImage`, and `@OmniaPreview` tooling.
* **Camera (`omnia-camera`)**: Cross-platform camera permission handling, torch toggle, and
  real-time barcode/QR scanning powered by CameraX + ML Kit on Android and AVFoundation + ML Kit
  (via SwiftPM) on iOS.

## Requirements

* **Kotlin**: `2.5.0+`
* **Compose Multiplatform**: `1.13.0+` (when using `omnia-ui` or `omnia-camera`)
* **Android**: `minSdk 26` (Android 8.0)
* **iOS**: `iOS 15.5+` (`iosArm64`)
* **JDK**: `11+`

## Installation

Artifacts are published to **GitHub Packages** (`esn-cy/omnia-kmp`).

1. Add the repository to your project's `settings.gradle.kts`:
   ```kotlin
   dependencyResolutionManagement {
       repositories {
           google()
           mavenCentral()
           maven {
               name = "GitHubPackages"
               url = uri("https://maven.pkg.github.com/esn-cy/omnia-kmp")
               credentials {
                   username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
                   password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
               }
           }
       }
   }
   ```
2. Add the modules you need to your `commonMain` dependencies:
   ```kotlin
   commonMain.dependencies {
       implementation("org.esncy.omnia.library:omnia-core:0.1.0")
       implementation("org.esncy.omnia.library:omnia-auth:0.1.0")
       implementation("org.esncy.omnia.library:omnia-ui:0.1.0")
       implementation("org.esncy.omnia.library:omnia-camera:0.1.0")
   }
   ```

> **Android Initialization:** Call `ContextProvider.init(applicationContext)` once in your
> `Application.onCreate()` before using `omnia-core` or `omnia-auth`.

## Documentation

Full guides, platform setup instructions, and Dokka API references are available at:

* **Documentation & API Reference**: [docs.esncy.org/omnia-kmp](https://docs.esncy.org/omnia-kmp/)

## Local Development

* **Composite build**: Add `includeBuild("../Omnia Library")` in a consumer's `settings.gradle.kts`
  to iterate locally without publishing.
* **Publish to Maven Local**:
  ```bash
  ./gradlew publishToMavenLocal
  ```
* **Generate Dokka HTML**:
  ```bash
  ./gradlew :dokkaGeneratePublicationHtml
  ```
* **Release**: Pushing a `v*` tag (e.g., `v0.1.0`)
  triggers [publish.yml](.github/workflows/publish.yml) on `macos-latest` to publish Android, iOS,
  and KMP metadata artifacts to GitHub Packages.
