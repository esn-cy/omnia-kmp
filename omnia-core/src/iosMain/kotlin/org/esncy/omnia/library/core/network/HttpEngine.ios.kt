package org.esncy.omnia.library.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

actual val httpEngine: HttpClientEngineFactory<*> = Darwin
