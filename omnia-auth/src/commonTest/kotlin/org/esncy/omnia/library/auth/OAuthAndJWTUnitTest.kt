package org.esncy.omnia.library.auth

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.esncy.omnia.library.core.exceptions.ConfigurationException
import org.esncy.omnia.library.core.network.createPublicHttpClient
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal fun buildTestJWT(payloadJSON: String): String {
    val header = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        .encode("""{"alg":"RS256","typ":"JWT"}""".encodeToByteArray())
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        .encode(payloadJSON.encodeToByteArray())
    return "$header.$payload.signature"
}

class OAuthAndJWTUnitTest {
    private val defaultConfig = OAuthConfig(
        clientId = "omnia-app",
        redirectUri = "org.esncy.omnia://auth/callback",
        scopes = listOf("openid", "profile", "events:write"),
    )

    @Test
    fun oAuthConfigExtractsCallbackSchemeAndUsesDefaultPaths() {
        assertEquals("org.esncy.omnia", defaultConfig.callbackScheme)
        assertEquals("/oauth/authorize", defaultConfig.authorizePath)
        assertEquals("/oauth/token", defaultConfig.tokenPath)

        val custom = OAuthConfig(
            clientId = "custom",
            redirectUri = "myapp://cb",
            scopes = listOf("read"),
            authorizePath = "/v2/auth",
            tokenPath = "/v2/token",
        )
        assertEquals("myapp", custom.callbackScheme)
        assertEquals("/v2/auth", custom.authorizePath)
        assertEquals("/v2/token", custom.tokenPath)
    }

    @Test
    fun decodeJWTPayloadParsesValidTokensAndDefaults() {
        val fullToken = buildTestJWT(
            """
            {
              "sub": "user-123",
              "permissions": ["events:read", "cards:scan"],
              "name": "Elena Papadopoulou",
              "email": "elena@esncy.org",
              "avatar_url": "https://cdn.esncy.org/avatar.png",
              "exp": 1893456000
            }
            """.trimIndent()
        )
        val payload = decodeJwtPayload(fullToken)
        assertNotNull(payload)
        assertEquals(listOf("events:read", "cards:scan"), payload.permissions)
        assertEquals("Elena Papadopoulou", payload.name)
        assertEquals("elena@esncy.org", payload.email)
        assertEquals("https://cdn.esncy.org/avatar.png", payload.avatarUrl)

        val minimalToken = buildTestJWT("{}")
        val minimal = decodeJwtPayload(minimalToken)
        assertNotNull(minimal)
        assertEquals(emptyList(), minimal.permissions)
        assertEquals("", minimal.name)
        assertNull(minimal.email)
        assertNull(minimal.avatarUrl)
    }

    @Test
    fun decodeJWTPayloadReturnsNullOnMalformedInput() {
        assertNull(decodeJwtPayload(""))
        assertNull(decodeJwtPayload("not-a-jwt"))
        assertNull(decodeJwtPayload("header.!!!invalid-base64!!!.sig"))
        assertNull(decodeJwtPayload("header.${Base64.UrlSafe.encode("not json".encodeToByteArray())}.sig"))
    }

    @Test
    fun pkceCryptoMatchesRFC7636VectorAndGeneratesRandomBytes() {
        // RFC 7636 Appendix B test vector
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val digest = sha256(verifier.encodeToByteArray())
        val challenge = Base64.UrlSafe.encode(digest).replace("=", "")
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challenge)
        assertEquals(32, digest.size)

        val b1 = randomBytes(32)
        val b2 = randomBytes(32)
        assertEquals(32, b1.size)
        assertEquals(32, b2.size)
        assertFalse(b1.contentEquals(b2), "Consecutive randomBytes calls should not collide")
    }

    @Test
    fun buildAuthorizeURLFormatsParametersAndRequiresNonBlankDomain() {
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val client = OAuthClient(
            defaultConfig,
            domainFlow,
            createPublicHttpClient(engine = MockEngine { respond("") })
        )

        val url = client.buildAuthorizeUrl("test-challenge-123")
        assertEquals(
            "https://portal.esncy.org/oauth/authorize?" +
                "response_type=code&" +
                "client_id=omnia-app&" +
                "scope=openid%20profile%20events:write&" +
                "code_challenge=test-challenge-123&" +
                "code_challenge_method=S256&" +
                "redirect_uri=org.esncy.omnia://auth/callback",
            url,
        )

        domainFlow.value = null
        val exNull = assertFailsWith<ConfigurationException> { client.buildAuthorizeUrl("abc") }
        assertEquals(listOf("Server Domain"), exNull.configTitles)

        domainFlow.value = "   "
        assertFailsWith<ConfigurationException> { client.buildAuthorizeUrl("abc") }
    }

    @Test
    fun exchangeAuthorizationCodeSendsExpectedFormAndParsesResult() = runTest {
        val jwt = buildTestJWT("""{"name":"Andy","permissions":["admin"]}""")
        var capturedURL = ""
        var capturedParams = mapOf<String, String>()

        val mockEngine = MockEngine { request ->
            capturedURL = request.url.toString()
            val form = request.body as FormDataContent
            capturedParams = form.formData.entries().associate { [k, v] -> k to v.first() }
            respond(
                content = """{"access_token":"$jwt","refresh_token":"ref-999","expires_in":3600}""",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString()
                ),
            )
        }

        val publicClient = createPublicHttpClient(engine = mockEngine)
        val oAuthClient =
            OAuthClient(defaultConfig, MutableStateFlow("portal.esncy.org"), publicClient)

        try {
            val result = oAuthClient.exchangeAuthorizationCode(
                code = "auth-code-42",
                codeVerifier = "verifier-xyz"
            )
            assertNotNull(result)
            assertEquals("https://portal.esncy.org/oauth/token", capturedURL)
            assertEquals("authorization_code", capturedParams["grant_type"])
            assertEquals("omnia-app", capturedParams["client_id"])
            assertEquals("auth-code-42", capturedParams["code"])
            assertEquals("verifier-xyz", capturedParams["code_verifier"])
            assertEquals("org.esncy.omnia://auth/callback", capturedParams["redirect_uri"])
            assertEquals(jwt, result.tokens.accessToken)
            assertEquals("ref-999", result.tokens.refreshToken)
            assertEquals(3600, result.tokens.expiresIn)
            assertEquals("Andy", result.payload?.name)
            assertEquals(listOf("admin"), result.payload?.permissions)
        } finally {
            publicClient().close()
        }
    }

    @Test
    fun exchangeAuthorizationCodeReturnsNullOnServerFailureAndThrowsWhenDomainMissing() = runTest {
        val failingEngine = MockEngine {
            respond(
                content = """{"error":"invalid_grant"}""",
                status = HttpStatusCode.BadRequest,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString()
                ),
            )
        }
        val publicClient = createPublicHttpClient(engine = failingEngine)
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val oAuthClient = OAuthClient(defaultConfig, domainFlow, publicClient)

        try {
            assertNull(oAuthClient.exchangeAuthorizationCode("bad-code", "verifier"))

            domainFlow.value = ""
            assertFailsWith<ConfigurationException> {
                oAuthClient.exchangeAuthorizationCode("code", "verifier")
            }
            assertTrue(true)
        } finally {
            publicClient().close()
        }
    }
}
