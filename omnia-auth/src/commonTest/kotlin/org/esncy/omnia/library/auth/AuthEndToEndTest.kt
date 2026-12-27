package org.esncy.omnia.library.auth

import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.Serializable
import org.esncy.omnia.library.core.network.createPublicHttpClient
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthEndToEndTest {
    private val testDispatcher = StandardTestDispatcher()

    private val config = OAuthConfig(
        clientId = "omnia-e2e",
        redirectUri = "org.esncy.omnia://auth/callback",
        scopes = listOf("openid", "profile"),
    )

    @Serializable
    private data class ProtectedResource(val message: String)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun endToEndPKCELoginPersistsTokensAndUpdatesStateFlows() = runTest(testDispatcher) {
        val jwt = buildTestJWT("""{"name":"Maria","permissions":["cards:read","events:manage"]}""")
        val mockEngine = MockEngine {
            respond(
                content = """{"access_token":"$jwt","refresh_token":"refresh-initial","expires_in":3600}""",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString()
                ),
            )
        }

        val store = FakePreferencesStore()
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val publicClient = createPublicHttpClient(engine = mockEngine)
        val vm = TokenViewModel(config, domainFlow, store, publicClient)

        val collectorJob = launch { vm.state.collect {} }
        try {
            advanceUntilIdle()
            assertEquals(TokenUIState.LoggedOut, vm.state.value)
            assertNull(vm.tokenFlow.value)
            assertEquals(AuthUIState.Idle, vm.authState.value)

            // handleCallback while Idle must be ignored
            vm.handleCallback("stray-code")
            assertEquals(AuthUIState.Idle, vm.authState.value)

            // Start PKCE login
            val authorizeURL = vm.startLogin()
            val inProgress = assertIs<AuthUIState.InProgress>(vm.authState.value)
            assertEquals(128, inProgress.verifier.length)

            val expectedChallenge = Base64.UrlSafe
                .encode(sha256(inProgress.verifier.encodeToByteArray()))
                .replace("=", "")
            assertTrue(authorizeURL.contains("code_challenge=$expectedChallenge"))
            assertTrue(authorizeURL.startsWith("https://portal.esncy.org/oauth/authorize?"))

            // Complete callback
            vm.handleCallback("valid-code")
            val settledAuth = vm.authState.first { it !is AuthUIState.Authenticating }
            advanceUntilIdle()

            assertEquals(AuthUIState.Idle, settledAuth)
            val loggedIn = assertIs<TokenUIState.LoggedIn>(vm.state.value)
            assertEquals(jwt, loggedIn.token.access)
            assertEquals("refresh-initial", loggedIn.token.refresh)
            assertEquals("Maria", loggedIn.token.name)
            assertEquals(setOf("cards:read", "events:manage"), loggedIn.token.permissions.toSet())
            assertEquals(loggedIn.token, vm.tokenFlow.value)

            // Logout clears persisted tokens
            vm.logout()
            advanceUntilIdle()
            assertEquals(TokenUIState.LoggedOut, vm.state.value)
            assertNull(vm.tokenFlow.value)
        } finally {
            collectorJob.cancel()
            publicClient().close()
        }
    }

    @Test
    fun domainChangeOrClearAutomaticallyLogsUserOut() = runTest(testDispatcher) {
        val store = FakePreferencesStore(
            mapOf(
                "accessToken" to "tok-1",
                "refreshToken" to "ref-1",
                "nameOfUser" to "Andy",
            )
        )
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val vm = TokenViewModel(
            config,
            domainFlow,
            store,
            createPublicHttpClient(engine = MockEngine { respond("") })
        )
        val collectorJob = launch { vm.state.collect {} }

        try {
            advanceUntilIdle()
            assertIs<TokenUIState.LoggedIn>(vm.state.value)

            // Emitting the same domain should NOT log out
            domainFlow.value = "portal.esncy.org"
            advanceUntilIdle()
            assertIs<TokenUIState.LoggedIn>(vm.state.value)

            // Switching to a different domain logs out
            domainFlow.value = "staging.esncy.org"
            advanceUntilIdle()
            assertEquals(TokenUIState.LoggedOut, vm.state.value)

            // Re-login and clear domain -> logs out
            vm.saveTokens(accessToken = "tok-2", refreshToken = "ref-2", name = "Andy")
            advanceUntilIdle()
            assertIs<TokenUIState.LoggedIn>(vm.state.value)

            domainFlow.value = "  "
            advanceUntilIdle()
            assertEquals(TokenUIState.LoggedOut, vm.state.value)
        } finally {
            collectorJob.cancel()
        }
    }

    @Test
    fun failedTokenExchangeSetsAuthErrorAndStoreFailureSetsTokenError() = runTest(testDispatcher) {
        val failingEngine = MockEngine { respond("error", HttpStatusCode.InternalServerError) }
        val store = FakePreferencesStore()
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val publicClient = createPublicHttpClient(engine = failingEngine)
        val vm = TokenViewModel(config, domainFlow, store, publicClient)

        try {
            vm.startLogin()
            vm.handleCallback("code")
            val settledError = vm.authState.first { it !is AuthUIState.Authenticating }
            advanceUntilIdle()
            val error = assertIs<AuthUIState.Error>(settledError)
            assertNotNull(error.error)
        } finally {
            publicClient().close()
        }

        val brokenStore = FakePreferencesStore(readFailure = IllegalStateException("disk corrupt"))
        val brokenVm = TokenViewModel(
            config,
            MutableStateFlow("portal.esncy.org"),
            brokenStore,
            createPublicHttpClient(engine = MockEngine { respond("") }),
        )
        val state = brokenVm.state.first { it !is TokenUIState.Loading }
        val tokenError = assertIs<TokenUIState.Error>(state)
        assertEquals("disk corrupt", tokenError.error?.message)
    }

    @Test
    fun authenticatedHTTPClientRefreshesTokenOn401AndRetriesRequest() = runTest(testDispatcher) {
        val initialAccess = buildTestJWT("""{"name":"Old","permissions":["read"]}""")
        val refreshedAccess =
            buildTestJWT("""{"name":"Refreshed User","permissions":["read","write"]}""")

        val store = FakePreferencesStore(
            mapOf(
                "accessToken" to initialAccess,
                "refreshToken" to "old-refresh",
                "nameOfUser" to "Old",
            )
        )
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val vm = TokenViewModel(
            config,
            domainFlow,
            store,
            createPublicHttpClient(engine = MockEngine { respond("") })
        )
        val collectorJob = launch { vm.state.collect {} }
        advanceUntilIdle()

        var protectedCalls = 0
        var refreshCalls = 0

        val apiEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/secret" -> {
                    protectedCalls++
                    val authHeader = request.headers[HttpHeaders.Authorization]
                    if (authHeader == "Bearer $refreshedAccess") {
                        respond(
                            content = """{"message":"welcome"}""",
                            status = HttpStatusCode.OK,
                            headers = headersOf(
                                HttpHeaders.ContentType,
                                ContentType.Application.Json.toString()
                            ),
                        )
                    } else {
                        respond(
                            content = """{"error":{"code":"EXPIRED","message":"Token expired"}}""",
                            status = HttpStatusCode.Unauthorized,
                            headers = headersOf(
                                HttpHeaders.ContentType,
                                ContentType.Application.Json.toString()
                            ),
                        )
                    }
                }

                "/oauth/token" -> {
                    refreshCalls++
                    respond(
                        content = """{"access_token":"$refreshedAccess","refresh_token":"new-refresh","expires_in":3600}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString()
                        ),
                    )
                }

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val authClient = createAuthenticatedHttpClient(tokenViewModel = vm, engine = apiEngine)
        try {
            val resource: ProtectedResource =
                authClient().get("https://portal.esncy.org/api/secret").body()
            advanceUntilIdle()

            assertEquals("welcome", resource.message)
            assertEquals(2, protectedCalls)
            assertEquals(1, refreshCalls)
            val updated = assertIs<TokenUIState.LoggedIn>(vm.state.value)
            assertEquals(refreshedAccess, updated.token.access)
            assertEquals("new-refresh", updated.token.refresh)
            assertEquals("Refreshed User", updated.token.name)
            assertEquals(setOf("read", "write"), updated.token.permissions.toSet())
        } finally {
            collectorJob.cancel()
            authClient().close()
        }
    }

    @Test
    fun authenticatedHTTPClientLogsOutWhenRefreshReturns401() = runTest(testDispatcher) {
        val store = FakePreferencesStore(
            mapOf(
                "accessToken" to "expired-token",
                "refreshToken" to "revoked-refresh",
                "nameOfUser" to "User",
            )
        )
        val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
        val vm = TokenViewModel(
            config,
            domainFlow,
            store,
            createPublicHttpClient(engine = MockEngine { respond("") })
        )
        val collectorJob = launch { vm.state.collect {} }
        advanceUntilIdle()
        assertIs<TokenUIState.LoggedIn>(vm.state.value)

        val apiEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/secret" -> respond("", HttpStatusCode.Unauthorized)
                "/oauth/token" -> respond(
                    """{"error":"invalid_grant"}""",
                    HttpStatusCode.Unauthorized
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val authClient = createAuthenticatedHttpClient(tokenViewModel = vm, engine = apiEngine)
        try {
            val response = authClient().get("https://portal.esncy.org/api/secret")
            advanceUntilIdle()

            assertEquals(HttpStatusCode.Unauthorized, response.status)
            assertEquals(TokenUIState.LoggedOut, vm.state.value)
            assertNull(vm.tokenFlow.value)
        } finally {
            collectorJob.cancel()
            authClient().close()
        }
    }

    @Test
    fun edgeCasesForDefaultClientBlankDomainRefresh400AndStoreEditFailure() =
        runTest(testDispatcher) {
            // Default publicClient constructor + default AuthenticatedHttpClient engine + default saveTokens args
            val defaultStore = FakePreferencesStore()
            val domainFlow = MutableStateFlow<String?>("portal.esncy.org")
            val defaultVM = TokenViewModel(config, domainFlow, defaultStore)
            defaultVM.saveTokens()
            val defaultAuthClient = createAuthenticatedHttpClient(tokenViewModel = defaultVM)
            defaultAuthClient().close()

            // handleCallback when domain is cleared mid-flow catches ConfigurationException -> AuthUIState.Error
            defaultVM.startLogin()
            domainFlow.value = null
            defaultVM.handleCallback("code-after-domain-cleared")
            val authErr = defaultVM.authState.first { it !is AuthUIState.Authenticating }
            assertIs<AuthUIState.Error>(authErr)

            // updateTokens swallows store edit errors cleanly
            val failingEditStore =
                FakePreferencesStore(editFailure = IllegalStateException("disk full"))
            val failingVM = TokenViewModel(
                config,
                MutableStateFlow("portal.esncy.org"),
                failingEditStore,
                createPublicHttpClient(engine = MockEngine { respond("") })
            )
            failingVM.updateTokens(accessToken = "a", refreshToken = "r")
            advanceUntilIdle()

            // AuthenticatedHttpClient when logged out (loadTokens == null) and when domain is blank (refreshTokens == null)
            var capturedAuthHeader: String? = "unset"
            var refreshCalled = false
            val engine = MockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/public-or-401" -> {
                        capturedAuthHeader = request.headers[HttpHeaders.Authorization]
                        respond("", HttpStatusCode.Unauthorized)
                    }

                    "/oauth/token" -> {
                        refreshCalled = true
                        respond("", HttpStatusCode.BadRequest)
                    }

                    else -> respond("", HttpStatusCode.NotFound)
                }
            }
            val blankDomainFlow = MutableStateFlow<String?>("")
            val loggedOutVM = TokenViewModel(
                config,
                blankDomainFlow,
                FakePreferencesStore(),
                createPublicHttpClient(engine = MockEngine { respond("") })
            )
            val client =
                createAuthenticatedHttpClient(tokenViewModel = loggedOutVM, engine = engine)
            try {
                val res = client().get("https://portal.esncy.org/api/public-or-401")
                assertEquals(HttpStatusCode.Unauthorized, res.status)
                assertNull(capturedAuthHeader)
                assertEquals(false, refreshCalled)
            } finally {
                client().close()
            }

            // 400 BadRequest during refresh also logs out
            val store400 =
                FakePreferencesStore(mapOf("accessToken" to "exp", "refreshToken" to "bad-ref"))
            val vm400 = TokenViewModel(
                config,
                MutableStateFlow("portal.esncy.org"),
                store400,
                createPublicHttpClient(engine = MockEngine { respond("") })
            )
            val job400 = launch { vm400.state.collect {} }
            advanceUntilIdle()
            val client400 = createAuthenticatedHttpClient(tokenViewModel = vm400, engine = engine)
            try {
                val res = client400().get("https://portal.esncy.org/api/public-or-401")
                advanceUntilIdle()
                assertEquals(HttpStatusCode.Unauthorized, res.status)
                assertTrue(refreshCalled)
                assertEquals(TokenUIState.LoggedOut, vm400.state.value)
            } finally {
                job400.cancel()
                client400().close()
            }
        }
}
