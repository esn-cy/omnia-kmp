package org.esncy.omnia.library.core.platform

import android.content.Context

/**
 * Holds the Android application [Context] for core library components (such as DataStore).
 *
 * Call [init] once in `Application.onCreate()` before accessing DataStore or platform services.
 */
object ContextProvider {
    private var appContext: Context? = null

    /**
     * Stores the application [Context] derived from [context].
     */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /**
     * Returns the initialized application [Context].
     *
     * @throws IllegalStateException if [init] has not been called yet.
     */
    fun get(): Context = appContext
        ?: throw IllegalStateException(
            "ContextProvider has not been initialized. Call ContextProvider.init(context) in your Application class."
        )
}
