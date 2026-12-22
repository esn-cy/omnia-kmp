package org.esncy.omnia.library.core.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.android.Android

actual val httpEngine: HttpClientEngineFactory<*> = Android
