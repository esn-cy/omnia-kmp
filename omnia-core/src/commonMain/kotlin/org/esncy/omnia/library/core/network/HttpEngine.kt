package org.esncy.omnia.library.core.network

import io.ktor.client.engine.HttpClientEngineFactory

/**
 * Platform-specific Ktor [HttpClientEngineFactory] (`Android` on Android, `Darwin` on iOS).
 */
expect val httpEngine: HttpClientEngineFactory<*>
