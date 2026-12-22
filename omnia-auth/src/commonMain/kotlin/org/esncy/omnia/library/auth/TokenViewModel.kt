package org.esncy.omnia.library.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.esncy.omnia.library.core.network.PublicHttpClient
import org.esncy.omnia.library.core.network.createPublicHttpClient
import kotlin.io.encoding.Base64

/**
 * Persisted authentication session state exposed by [TokenViewModel].
 */
sealed interface TokenUIState {
    /** Tokens are being loaded from [DataStore]. */
    data object Loading : TokenUIState

    /** No valid tokens are stored. */
    data object LoggedOut : TokenUIState

    /** A valid [token] session is stored. */
    data class LoggedIn(val token: AuthToken) : TokenUIState

    /** An error occurred while reading persisted tokens. */
    data class Error(val error: Exception? = null) : TokenUIState
}

/**
 * Interactive OAuth login flow state exposed by [TokenViewModel.authState].
 */
sealed interface AuthUIState {
    /** No login flow is currently active. */
    data object Idle : AuthUIState

    /** Browser authorization has been launched with a generated PKCE [verifier]. */
    data class InProgress(val verifier: String) : AuthUIState

    /** Exchanging the authorization code for tokens. */
    data object Authenticating : AuthUIState

    /** The login flow failed with [error]. */
    data class Error(val error: Exception? = null) : AuthUIState
}

/**
 * Shared [ViewModel] managing OAuth 2.0 + PKCE login, token persistence in [DataStore], and
 * automatic logout when the configured server domain changes or is cleared.
 *
 * @param config OAuth client configuration for the host app.
 * @param domainFlow Reactive stream of the currently configured server domain (without scheme).
 * @param dataStore Preferences [DataStore] used to persist tokens and user metadata.
 * @param publicClient Unauthenticated HTTP client used for token exchange.
 */
class TokenViewModel(
    val config: OAuthConfig,
    val domainFlow: StateFlow<String?>,
    private val dataStore: DataStore<Preferences>,
    publicClient: PublicHttpClient = createPublicHttpClient(),
) : ViewModel() {
    private val oAuthClient = OAuthClient(
        config = config,
        domainFlow = domainFlow,
        publicClient = publicClient,
    )

    private val keyAccessToken = stringPreferencesKey("accessToken")
    private val keyRefreshToken = stringPreferencesKey("refreshToken")
    private val keyPermissions = stringSetPreferencesKey("permissions")
    private val keyNameOfUser = stringPreferencesKey("nameOfUser")

    /** Observable authentication session state backed by [dataStore]. */
    val state: StateFlow<TokenUIState> = dataStore.data
        .map { prefs ->
            val accessToken = prefs[keyAccessToken]
            val refreshToken = prefs[keyRefreshToken]
            if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
                TokenUIState.LoggedOut
            } else {
                TokenUIState.LoggedIn(
                    AuthToken(
                        access = accessToken,
                        refresh = refreshToken,
                        permissions = prefs[keyPermissions]?.toList() ?: emptyList(),
                        name = prefs[keyNameOfUser] ?: "",
                    )
                )
            }
        }
        .catch { emit(TokenUIState.Error(it as? Exception)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TokenUIState.Loading,
        )

    private val _authState = MutableStateFlow<AuthUIState>(AuthUIState.Idle)

    /** Observable state of an in-flight browser login flow. */
    val authState: StateFlow<AuthUIState> = _authState.asStateFlow()

    /** Eagerly updated convenience flow of the active [AuthToken], or `null` when logged out. */
    val tokenFlow: StateFlow<AuthToken?> = state
        .map { (it as? TokenUIState.LoggedIn)?.token }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            var lastNonBlankDomain: String? = domainFlow.value?.takeIf { it.isNotBlank() }
            domainFlow.drop(1).collect { newDomain ->
                val normalized = newDomain?.takeIf { it.isNotBlank() }
                if (normalized == null || (lastNonBlankDomain != null && normalized != lastNonBlankDomain)) {
                    logout()
                }
                if (normalized != null) {
                    lastNonBlankDomain = normalized
                }
            }
        }
    }

    /**
     * Generates a fresh PKCE `S256` verifier/challenge pair, moves [authState] to
     * [AuthUIState.InProgress], and returns the authorization URL to launch in [AuthLauncher].
     */
    fun startLogin(): String {
        val verifier = Base64.UrlSafe
            .encode(randomBytes(128))
            .slice(0..127)

        val challenge = Base64.UrlSafe
            .encode(sha256(verifier.encodeToByteArray()))
            .replace("=", "")

        val authorizeUrl = oAuthClient.buildAuthorizeUrl(challenge)
        _authState.value = AuthUIState.InProgress(verifier)
        return authorizeUrl
    }

    /**
     * Completes an in-progress login flow by exchanging [code] for tokens and persisting them.
     */
    fun handleCallback(code: String) {
        val currentState = _authState.value
        if (currentState !is AuthUIState.InProgress) return

        val verifier = currentState.verifier
        _authState.value = AuthUIState.Authenticating

        viewModelScope.launch {
            try {
                val result = oAuthClient.exchangeAuthorizationCode(code, verifier)
                if (result != null) {
                    saveTokens(
                        accessToken = result.tokens.accessToken,
                        refreshToken = result.tokens.refreshToken,
                        permissions = result.payload?.permissions?.toSet() ?: emptySet(),
                        name = result.payload?.name ?: "",
                    )
                    _authState.value = AuthUIState.Idle
                } else {
                    _authState.value =
                        AuthUIState.Error(Exception("Failed to exchange authorization code."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authState.value = AuthUIState.Error(e)
            }
        }
    }

    /** Clears stored tokens and logs the current user out. */
    fun logout() {
        updateTokens()
    }

    /** Persists updated tokens and decoded user metadata to [dataStore]. */
    suspend fun saveTokens(
        accessToken: String = "",
        refreshToken: String = "",
        permissions: Set<String> = emptySet(),
        name: String = "",
    ) {
        dataStore.edit { preferences ->
            preferences[keyAccessToken] = accessToken
            preferences[keyRefreshToken] = refreshToken
            preferences[keyPermissions] = permissions
            preferences[keyNameOfUser] = name
        }
    }

    /** Asynchronously persists updated tokens and decoded user metadata to [dataStore]. */
    fun updateTokens(
        accessToken: String = "",
        refreshToken: String = "",
        permissions: Set<String> = emptySet(),
        name: String = "",
    ) {
        viewModelScope.launch {
            try {
                saveTokens(accessToken, refreshToken, permissions, name)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }
}
