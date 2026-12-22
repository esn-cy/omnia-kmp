package org.esncy.omnia.library.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.esncy.omnia.library.core.network.omniaJson
import kotlin.io.encoding.Base64

/**
 * Raw OAuth 2.0 token endpoint response.
 */
@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Int,
)

/**
 * Decoded claims extracted from an OAuth JWT access token payload.
 *
 * @param permissions Backend permission strings granted to the authenticated user.
 * @param name Display name of the authenticated user.
 * @param email Optional email claim if included in the token.
 * @param avatarUrl Optional profile avatar URL if included in the token.
 */
@Serializable
data class JwtTokenPayload(
    @SerialName("permissions") val permissions: List<String> = emptyList(),
    @SerialName("name") val name: String = "",
    @SerialName("email") val email: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

/**
 * Combined result of exchanging an OAuth authorization code for tokens.
 */
data class AuthLoginResult(
    val tokens: TokenResponse,
    val payload: JwtTokenPayload?,
)

/**
 * Persisted authentication session held in [TokenViewModel].
 */
data class AuthToken(
    val access: String,
    val refresh: String,
    val permissions: List<String> = emptyList(),
    val name: String = "",
)

/**
 * Decodes the Base64URL payload segment of a JWT access token into [JwtTokenPayload],
 * returning `null` if the token is malformed or cannot be deserialized.
 */
fun decodeJwtPayload(token: String): JwtTokenPayload? = try {
    val payloadPart = token.split(".")[1]
    val decoded = Base64.UrlSafe
        .withPadding(Base64.PaddingOption.ABSENT)
        .decode(payloadPart)
        .decodeToString()
    omniaJson.decodeFromString<JwtTokenPayload>(decoded)
} catch (_: Exception) {
    null
}
