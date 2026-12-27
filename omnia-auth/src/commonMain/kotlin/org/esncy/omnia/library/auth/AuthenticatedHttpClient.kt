package org.esncy.omnia.library.auth

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.forms.submitForm
import io.ktor.http.Parameters
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.esncy.omnia.library.core.network.httpEngine
import org.esncy.omnia.library.core.network.omniaJson
import kotlin.jvm.JvmInline

/**
 * Type-safe wrapper around an authenticated Ktor [HttpClient] configured with Bearer token
 * injection and automatic refresh via [TokenViewModel].
 */
@JvmInline
value class AuthenticatedHttpClient(val client: HttpClient) {
    /** Returns the underlying Ktor [HttpClient]. */
    operator fun invoke(): HttpClient = client
}

/**
 * Creates an [AuthenticatedHttpClient] backed by [httpEngine] and Ktor's Bearer [Auth] plugin.
 *
 * Automatically refreshes expired access tokens using [TokenViewModel.config] and logs out if the
 * server rejects the refresh token with `400` or `401`.
 */
fun createAuthenticatedHttpClient(
    tokenViewModel: TokenViewModel,
    json: Json = omniaJson,
    engine: HttpClientEngine? = null,
): AuthenticatedHttpClient {
    val configBlock: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(json)
        }

        install(Auth) {
            bearer {
                loadTokens {
                    val token = tokenViewModel.tokenFlow.value
                    if (token != null && token.access.isNotEmpty() && token.refresh.isNotEmpty()) {
                        BearerTokens(token.access, token.refresh)
                    } else {
                        null
                    }
                }

                refreshTokens {
                    val domain = tokenViewModel.domainFlow.value
                    if (domain.isNullOrBlank()) {
                        return@refreshTokens null
                    }

                    val response = client.submitForm(
                        url = "https://$domain${tokenViewModel.config.tokenPath}",
                        formParameters = Parameters.build {
                            append("grant_type", "refresh_token")
                            append("refresh_token", oldTokens?.refreshToken ?: "")
                            append("client_id", tokenViewModel.config.clientId)
                        }
                    ) { markAsRefreshTokenRequest() }

                    if (response.status.value == 400 || response.status.value == 401) {
                        tokenViewModel.logout()
                        return@refreshTokens null
                    }

                    val responseBody: TokenResponse = response.body()
                    val payload = decodeJwtPayload(responseBody.accessToken)
                    tokenViewModel.saveTokens(
                        accessToken = responseBody.accessToken,
                        refreshToken = responseBody.refreshToken,
                        permissions = payload?.permissions?.toSet() ?: emptySet(),
                        name = payload?.name ?: "",
                    )
                    BearerTokens(responseBody.accessToken, responseBody.refreshToken)
                }
            }
        }
    }
    val client =
        if (engine != null) HttpClient(engine, configBlock) else HttpClient(httpEngine, configBlock)
    return AuthenticatedHttpClient(client)
}
