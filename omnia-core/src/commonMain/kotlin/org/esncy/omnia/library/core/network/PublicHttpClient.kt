package org.esncy.omnia.library.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.jvm.JvmInline

/**
 * Shared lenient [Json] configuration used across Omnia Ktor clients.
 */
val omniaJson: Json = Json {
    prettyPrint = true
    isLenient = true
    ignoreUnknownKeys = true
}

/**
 * Type-safe wrapper around an unauthenticated Ktor [HttpClient] configured with [omniaJson].
 */
@JvmInline
value class PublicHttpClient(val client: HttpClient) {
    /** Returns the underlying Ktor [HttpClient]. */
    operator fun invoke(): HttpClient = client
}

/**
 * Creates a new [PublicHttpClient] backed by [httpEngine] and [omniaJson].
 */
fun createPublicHttpClient(
    json: Json = omniaJson,
    engine: HttpClientEngine? = null,
): PublicHttpClient {
    val block: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(json)
        }
    }
    val client = if (engine != null) HttpClient(engine, block) else HttpClient(httpEngine, block)
    return PublicHttpClient(client)
}
