package org.esncy.omnia.library.auth

/**
 * OAuth 2.0 Authorization Code + PKCE (`S256`) configuration for an Omnia app.
 *
 * @param clientId OAuth client identifier registered on the backend.
 * @param redirectUri Custom URI scheme callback registered for the app (e.g. `"org.example.app://auth/callback"`).
 * @param scopes OAuth scopes requested during authorization.
 * @param authorizePath Relative authorization endpoint path on the active host. Defaults to `"/oauth/authorize"`.
 * @param tokenPath Relative token exchange/refresh endpoint path on the active host. Defaults to `"/oauth/token"`.
 */
data class OAuthConfig(
    val clientId: String,
    val redirectUri: String,
    val scopes: List<String>,
    val authorizePath: String = "/oauth/authorize",
    val tokenPath: String = "/oauth/token",
) {
    /**
     * Custom URL scheme extracted from [redirectUri] (used by iOS `ASWebAuthenticationSession`).
     */
    val callbackScheme: String
        get() = redirectUri.substringBefore("://")
}
