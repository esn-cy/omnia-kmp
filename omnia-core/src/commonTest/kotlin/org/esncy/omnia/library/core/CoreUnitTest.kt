package org.esncy.omnia.library.core

import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.esncy.omnia.library.core.exceptions.ConfigurationException
import org.esncy.omnia.library.core.network.OmniaApiError
import org.esncy.omnia.library.core.network.OmniaErrorEnvelope
import org.esncy.omnia.library.core.network.createPublicHttpClient
import org.esncy.omnia.library.core.network.omniaJson
import org.esncy.omnia.library.core.platform.BooleanKey
import org.esncy.omnia.library.core.platform.IntKey
import org.esncy.omnia.library.core.platform.StringKey
import org.esncy.omnia.library.core.platform.StringSetKey
import org.esncy.omnia.library.core.platform.booleanPreferenceKey
import org.esncy.omnia.library.core.platform.intPreferenceKey
import org.esncy.omnia.library.core.platform.stringPreferenceKey
import org.esncy.omnia.library.core.platform.stringSetPreferenceKey
import org.esncy.omnia.library.core.updates.UpdateResult
import org.esncy.omnia.library.core.updates.UpdateUIState
import org.esncy.omnia.library.core.updates.UpdateViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreUnitTest {
    @Serializable
    private data class SamplePayload(
        val id: Int,
        val title: String,
    )

    @Test
    fun configurationExceptionFormatsSingleAndMultipleTitles() {
        val single = ConfigurationException(listOf("Server Domain"))
        assertEquals(listOf("Server Domain"), single.configTitles)
        assertEquals("Configuration Error: Please check the Server Domain", single.message)

        val multiple = ConfigurationException(listOf("Server Domain", "Client ID", "Redirect URI"))
        assertEquals(
            "Configuration Error: Please check the Server Domain, Client ID, Redirect URI",
            multiple.message,
        )

        val empty = ConfigurationException(emptyList())
        assertEquals("Configuration Error: Please check the ", empty.message)
    }

    @Test
    fun omniaErrorEnvelopeSerializesAndDeserializesWithAndWithoutDetails() {
        val rawWithDetails = """
            {
              "error": {
                "code": "INVALID_INPUT",
                "message": "Email is required",
                "details": { "field": "email", "attempt": 2 },
                "extra_ignored_field": true
              }
            }
        """.trimIndent()

        val parsed = omniaJson.decodeFromString<OmniaErrorEnvelope>(rawWithDetails)
        assertEquals("INVALID_INPUT", parsed.error.code)
        assertEquals("Email is required", parsed.error.message)
        assertEquals(JsonPrimitive("email"), parsed.error.details?.get("field"))
        assertEquals(JsonPrimitive(2), parsed.error.details?.get("attempt"))

        val rawWithoutDetails = """{"error":{"code":"NOT_FOUND","message":"Missing"}}"""
        val parsedMinimal = omniaJson.decodeFromString<OmniaErrorEnvelope>(rawWithoutDetails)
        assertEquals("NOT_FOUND", parsedMinimal.error.code)
        assertEquals("Missing", parsedMinimal.error.message)
        assertNull(parsedMinimal.error.details)

        val roundTrip = OmniaErrorEnvelope(
            OmniaApiError(
                code = "RATE_LIMITED",
                message = "Too many requests",
                details = buildJsonObject { put("retryAfter", JsonPrimitive(60)) },
            )
        )
        val encoded = omniaJson.encodeToString(roundTrip)
        assertEquals(roundTrip, omniaJson.decodeFromString<OmniaErrorEnvelope>(encoded))
    }

    @Test
    fun publicHTTPClientDeserializesJSONAndIgnoresUnknownKeys() = runTest {
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/items/1" -> respond(
                    content = """{"id": 42, "title": "Omnia", "unknownField": "ignored"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(
                        HttpHeaders.ContentType,
                        ContentType.Application.Json.toString()
                    ),
                )

                "/error" -> respond(
                    content = """{"error": {"code": "BAD_REQUEST", "message": "Invalid query"}}""",
                    status = HttpStatusCode.BadRequest,
                    headers = headersOf(
                        HttpHeaders.ContentType,
                        ContentType.Application.Json.toString()
                    ),
                )

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        val publicClient = createPublicHttpClient(engine = mockEngine)
        try {
            val payload: SamplePayload =
                publicClient().get("https://api.example.com/items/1").body()
            assertEquals(SamplePayload(id = 42, title = "Omnia"), payload)

            val errorResponse = publicClient().get("https://api.example.com/error")
            assertEquals(HttpStatusCode.BadRequest, errorResponse.status)
            val envelope: OmniaErrorEnvelope = errorResponse.body()
            assertEquals("BAD_REQUEST", envelope.error.code)
            assertEquals("Invalid query", envelope.error.message)
        } finally {
            publicClient().close()
        }
    }

    @Test
    fun publicHTTPClientRespectsCustomJSONConfig() = runTest {
        val strictJSON = Json { ignoreUnknownKeys = false }
        val mockEngine = MockEngine {
            respond(
                content = """{"id": 7, "title": "Strict"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString()
                ),
            )
        }

        val publicClient = createPublicHttpClient(json = strictJSON, engine = mockEngine)
        try {
            val payload: SamplePayload = publicClient().get("https://api.example.com/strict").body()
            assertEquals(SamplePayload(7, "Strict"), payload)
        } finally {
            publicClient().close()
        }
    }

    @Test
    fun preferenceKeyFactoriesCreateTypedKeysWithExactNames() {
        val strKey = stringPreferenceKey("user_name")
        val intKey = intPreferenceKey("launch_count")
        val boolKey = booleanPreferenceKey("dark_mode")
        val setKey = stringSetPreferenceKey("roles")

        assertIs<StringKey>(strKey)
        assertIs<IntKey>(intKey)
        assertIs<BooleanKey>(boolKey)
        assertIs<StringSetKey>(setKey)

        assertEquals("user_name", strKey.name)
        assertEquals("launch_count", intKey.name)
        assertEquals("dark_mode", boolKey.name)
        assertEquals("roles", setKey.name)
    }

    @Test
    fun updateResultAndUpdateViewModelInitialState() {
        val noUpdate = UpdateResult(isUpdateAvailable = false)
        assertFalse(noUpdate.isUpdateAvailable)
        assertNull(noUpdate.updateInfo)

        val available =
            UpdateResult(isUpdateAvailable = true, updateInfo = "https://apps.apple.com/app/1")
        assertTrue(available.isUpdateAvailable)
        assertEquals("https://apps.apple.com/app/1", available.updateInfo)

        val vm = UpdateViewModel()
        assertEquals(UpdateUIState.Idle, vm.state.value)
        // Calling startUpdateFlow while Idle should be a safe no-op
        vm.startUpdateFlow()
        assertEquals(UpdateUIState.Idle, vm.state.value)
    }
}
