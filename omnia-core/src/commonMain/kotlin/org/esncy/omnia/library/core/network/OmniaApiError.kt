package org.esncy.omnia.library.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * Top-level error envelope returned by Omnia backend JSON APIs on `4xx` / `5xx` responses.
 */
@Serializable
data class OmniaErrorEnvelope(
    val error: OmniaApiError,
)

/**
 * Structured error payload nested inside [OmniaErrorEnvelope].
 *
 * @param code Machine-readable error code.
 * @param message Human-readable error description.
 * @param details Optional structured metadata specific to [code].
 */
@Serializable
data class OmniaApiError(
    val code: String,
    val message: String,
    val details: JsonObject? = null,
)
