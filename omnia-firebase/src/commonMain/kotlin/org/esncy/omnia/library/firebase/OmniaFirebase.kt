package org.esncy.omnia.library.firebase

/**
 * Firebase Web app configuration passed to [OmniaFirebase.initialize] on `wasmJs`.
 *
 * Ignored on Android (`google-services.json`) and iOS (`GoogleService-Info.plist`).
 */
data class FirebaseWebConfig(
    val apiKey: String,
    val authDomain: String,
    val projectId: String,
    val storageBucket: String? = null,
    val messagingSenderId: String? = null,
    val appId: String,
    val measurementId: String? = null,
)

/**
 * Custom performance trace backed by Firebase Performance Monitoring across Android, iOS, and `wasmJs`.
 *
 * Create instances via [OmniaFirebase.newTrace] or [OmniaFirebase.measure].
 */
class FirebaseTrace internal constructor(
    private val platformTrace: PlatformTrace,
) {
    /** Starts measuring this trace. */
    fun start() = platformTrace.start()

    /** Stops measuring this trace and submits it to Firebase Performance. */
    fun stop() = platformTrace.stop()

    /** Sets a custom numeric metric [name] to [value] on this trace. */
    fun putMetric(name: String, value: Long) = platformTrace.putMetric(name, value)

    /** Increments a custom numeric metric [name] by [by] (defaults to `1`). */
    fun incrementMetric(name: String, by: Long = 1L) = platformTrace.incrementMetric(name, by)

    /** Sets a custom string attribute [name] to [value] on this trace. */
    fun putAttribute(name: String, value: String) = platformTrace.putAttribute(name, value)

    /** Removes a previously set custom attribute [name] from this trace. */
    fun removeAttribute(name: String) = platformTrace.removeAttribute(name)
}

/**
 * Unified cross-platform entry point for Firebase **Analytics**, **Crashlytics**, and
 * **Performance Monitoring** across Android, iOS (`iosArm64`), and Web (`wasmJs`).
 */
object OmniaFirebase {
    /**
     * Initializes Firebase for the current platform.
     *
     * - **Android:** No-op (initialized automatically via `google-services.json`).
     * - **iOS:** Calls `FIRApp.configure()` if no default app is configured yet.
     * - **Web (`wasmJs`):** Initializes Firebase App, Analytics, and Performance using [webConfig].
     */
    fun initialize(webConfig: FirebaseWebConfig? = null) = FirebasePlatform.initialize(webConfig)

    // --- Performance Monitoring ---

    /** Creates a new (not yet started) [FirebaseTrace] with [name]. */
    fun newTrace(name: String): FirebaseTrace = FirebaseTrace(PlatformTrace(name))

    /**
     * Starts a [FirebaseTrace] named [name], executes [block], and guarantees [FirebaseTrace.stop]
     * is called even if [block] throws.
     */
    inline fun <T> measure(name: String, block: (FirebaseTrace) -> T): T {
        val trace = newTrace(name)
        trace.start()
        return try {
            block(trace)
        } finally {
            trace.stop()
        }
    }

    /** Enables or disables Firebase Performance data collection. */
    fun setPerformanceCollectionEnabled(enabled: Boolean) =
        FirebasePlatform.setPerformanceCollectionEnabled(enabled)

    // --- Analytics ---

    /**
     * Logs a Firebase Analytics event with [name] and optional typed [params]
     * (`String`, `Int`, `Long`, `Double`, `Float`, or `Boolean`).
     */
    fun logEvent(name: String, params: Map<String, Any> = emptyMap()) =
        FirebasePlatform.logEvent(name, params)

    /** Logs a standard `screen_view` Analytics event. */
    fun logScreenView(screenName: String, screenClass: String? = null) {
        val params = buildMap<String, Any> {
            put("screen_name", screenName)
            if (screenClass != null) put("screen_class", screenClass)
        }
        logEvent("screen_view", params)
    }

    /** Associates subsequent Analytics events and Crashlytics reports with [userId] (or clears it when `null`). */
    fun setUserId(userId: String?) {
        FirebasePlatform.setAnalyticsUserId(userId)
        FirebasePlatform.setCrashlyticsUserId(userId.orEmpty())
    }

    /** Sets a Firebase Analytics user property [name] to [value] (pass `null` to clear). */
    fun setUserProperty(name: String, value: String?) =
        FirebasePlatform.setUserProperty(name, value)

    /** Enables or disables Firebase Analytics collection. */
    fun setAnalyticsCollectionEnabled(enabled: Boolean) =
        FirebasePlatform.setAnalyticsCollectionEnabled(enabled)

    // --- Crashlytics ---

    /**
     * Records a non-fatal [throwable] in Crashlytics (on `wasmJs`, logs to `console.error`
     * and emits a non-fatal `exception` Analytics event).
     */
    fun recordException(throwable: Throwable) = FirebasePlatform.recordException(throwable)

    /** Appends a breadcrumb log [message] attached to subsequent Crashlytics reports. */
    fun log(message: String) = FirebasePlatform.log(message)

    /** Sets a custom [String] key-value pair on Crashlytics reports. */
    fun setCustomKey(key: String, value: String) = FirebasePlatform.setCustomKey(key, value)

    /** Sets a custom [Boolean] key-value pair on Crashlytics reports. */
    fun setCustomKey(key: String, value: Boolean) = FirebasePlatform.setCustomKey(key, value)

    /** Sets a custom [Int] key-value pair on Crashlytics reports. */
    fun setCustomKey(key: String, value: Int) = FirebasePlatform.setCustomKey(key, value)

    /** Sets a custom [Long] key-value pair on Crashlytics reports. */
    fun setCustomKey(key: String, value: Long) = FirebasePlatform.setCustomKey(key, value)

    /** Sets a custom [Double] key-value pair on Crashlytics reports. */
    fun setCustomKey(key: String, value: Double) = FirebasePlatform.setCustomKey(key, value)

    /** Enables or disables Firebase Crashlytics data collection (no-op on `wasmJs`). */
    fun setCrashlyticsCollectionEnabled(enabled: Boolean) =
        FirebasePlatform.setCrashlyticsCollectionEnabled(enabled)
}

internal expect class PlatformTrace(name: String) {
    fun start()
    fun stop()
    fun putMetric(name: String, value: Long)
    fun incrementMetric(name: String, by: Long)
    fun putAttribute(name: String, value: String)
    fun removeAttribute(name: String)
}

internal expect object FirebasePlatform {
    fun initialize(webConfig: FirebaseWebConfig?)
    fun setPerformanceCollectionEnabled(enabled: Boolean)
    fun logEvent(name: String, params: Map<String, Any>)
    fun setAnalyticsUserId(userId: String?)
    fun setUserProperty(name: String, value: String?)
    fun setAnalyticsCollectionEnabled(enabled: Boolean)
    fun recordException(throwable: Throwable)
    fun log(message: String)
    fun setCrashlyticsUserId(userId: String)
    fun setCustomKey(key: String, value: String)
    fun setCustomKey(key: String, value: Boolean)
    fun setCustomKey(key: String, value: Int)
    fun setCustomKey(key: String, value: Long)
    fun setCustomKey(key: String, value: Double)
    fun setCrashlyticsCollectionEnabled(enabled: Boolean)
}
