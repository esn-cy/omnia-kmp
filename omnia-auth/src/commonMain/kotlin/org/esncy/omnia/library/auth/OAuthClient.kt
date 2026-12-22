package org.esncy.omnia.library.auth

import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.http.Parameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import org.esncy.omnia.library.core.exceptions.ConfigurationException
import org.esncy.omnia.library.core.network.PublicHttpClient
import org.esncy.omnia.library.core.network.createPublicHttpClient

/**
 * Handles OAuth 2.0 Authorization Code + PKCE URL construction and token exchange against the
 * active domain provided by [domainFlow].
 */
class OAuthClient(
    private val config: OAuthConfig,
    private val domainFlow: StateFlow<String?>,
    private val publicClient: PublicHttpClient = createPublicHttpClient(),
) {
    private fun requireDomain(): String =
        domainFlow.value?.takeIf { it.isNotBlank() }
            ?: throw ConfigurationException(listOf("Server Domain"))

    /**
     * Builds the browser authorization URL with PKCE `S256` challenge parameters.
     */
    fun buildAuthorizeUrl(codeChallenge: String): String {
        val domain = requireDomain()
        val encodedScopes = config.scopes.joinToString("%20")
        return "https://$domain${config.authorizePath}?" +
                "response_type=code&" +
                "client_id=${config.clientId}&" +
                "scope=$encodedScopes&" +
                "code_challenge=$codeChallenge&" +
                "code_challenge_method=S256&" +
                "redirect_uri=${config.redirectUri}"
    }

    /**
     * Exchanges an authorization [code] and PKCE [codeVerifier] for access and refresh tokens.
     *
     * @return [AuthLoginResult] on success, or `null` if the request fails.
     */
    suspend fun exchangeAuthorizationCode(
        code: String,
        codeVerifier: String,
    ): AuthLoginResult? {
        val domain = requireDomain()
        return try {
            val response: TokenResponse = publicClient().submitForm(
                url = "https://$domain${config.tokenPath}",
                formParameters = Parameters.build {
                    append("grant_type", "authorization_code")
                    append("client_id", config.clientId)
                    append("code", code)
                    append("code_verifier", codeVerifier)
                    append("redirect_uri", config.redirectUri)
                }
            ).body()

            AuthLoginResult(
                tokens = response,
                payload = decodeJwtPayload(response.accessToken),
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }
    }
}
