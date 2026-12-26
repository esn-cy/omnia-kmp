package org.esncy.omnia.library.auth

/**
 * Contract for launching an OAuth authorisation URL in a platform-native web authentication flow.
 */
interface AuthLauncherInterface {
    /** Opens [url] in Chrome Custom Tabs (Android), `ASWebAuthenticationSession` (iOS), or a centered browser popup (`wasmJs`). */
    fun launchBrowser(url: String)
}

/**
 * Platform-specific OAuth browser launcher.
 *
 * @param callbackScheme Custom URI scheme registered for OAuth redirects on mobile (e.g. from [OAuthConfig.callbackScheme]).
 * @param activity Android `Context` / `Activity` used to launch Custom Tabs (unused on iOS and `wasmJs`).
 * @param onCodeReceived Invoked with the OAuth `code` query parameter on iOS and `wasmJs` (on Android, callbacks arrive via deep link intent).
 * @param onError Invoked with an error description if the authentication session fails, is blocked, or is cancelled.
 */
expect class AuthLauncher(
    callbackScheme: String,
    activity: Any? = null,
    onCodeReceived: ((String) -> Unit)? = null,
    onError: ((String) -> Unit)? = null,
) : AuthLauncherInterface {
    override fun launchBrowser(url: String)
}
