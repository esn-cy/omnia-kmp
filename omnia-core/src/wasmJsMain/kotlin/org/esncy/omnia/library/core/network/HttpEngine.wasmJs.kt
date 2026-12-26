package org.esncy.omnia.library.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js

actual val httpEngine: HttpClientEngineFactory<*> = Js