# Module omnia-auth

OAuth 2.0 Authorization Code + PKCE (`S256`) authentication built on `:omnia-core`.

- **Configuration & Models:** `OAuthConfig`, `TokenResponse`, `JwtTokenPayload`, `AuthToken`, and
  `decodeJwtPayload`.
- **Native PKCE Crypto:** Zero third-party crypto dependencies (`SecureRandom`/`MessageDigest` on
  Android, `SecRandomCopyBytes`/`CC_SHA256` on iOS).
- **Session & HTTP:** `OAuthClient`, `TokenViewModel` (DataStore-persisted),
  `AuthenticatedHttpClient` (Ktor Bearer auto-refresh), and `AuthLauncher` (Custom Tabs /
  `ASWebAuthenticationSession`).
