@file:OptIn(ExperimentalWasmJsInterop::class)

package org.esncy.omnia.library.firebase

@JsModule("firebase/app")
private external object FirebaseAppModule : JsAny {
    fun initializeApp(options: JsFirebaseOptions): JsFirebaseApp
    fun getApps(): JsAppsArray
}

@JsModule("firebase/analytics")
private external object FirebaseAnalyticsModule : JsAny {
    fun getAnalytics(app: JsFirebaseApp): JsAnalytics
    fun logEvent(analytics: JsAnalytics, eventName: String, eventParams: JsAny?)
    fun setUserId(analytics: JsAnalytics, id: String?)
    fun setUserProperties(analytics: JsAnalytics, properties: JsAny)
    fun setAnalyticsCollectionEnabled(analytics: JsAnalytics, enabled: Boolean)
}

@JsModule("firebase/performance")
private external object FirebasePerformanceModule : JsAny {
    fun getPerformance(app: JsFirebaseApp): JsPerformance
    fun trace(performance: JsPerformance, traceName: String): JsPerformanceTrace
}

private external interface JsAppsArray : JsAny {
    val length: Int
}

private external interface JsFirebaseApp : JsAny

private external interface JsFirebaseOptions : JsAny {
    var apiKey: String
    var authDomain: String
    var projectId: String
    var storageBucket: String?
    var messagingSenderId: String?
    var appId: String
    var measurementId: String?
}

private external interface JsAnalytics : JsAny

internal external interface JsPerformance : JsAny {
    var dataCollectionEnabled: Boolean
}

private external interface JsPerformanceTrace : JsAny {
    fun start()
    fun stop()
    fun putMetric(metricName: String, num: Double)
    fun incrementMetric(metricName: String, num: Double)
    fun putAttribute(attr: String, value: String)
    fun removeAttribute(attr: String)
}

@JsName("console")
private external object Console : JsAny {
    fun error(message: String)
}

private fun newJsObject(): JsAny = js("({})")
private fun newFirebaseOptions(): JsFirebaseOptions = js("({})")
private fun setJsProperty(target: JsAny, key: String, value: JsAny?) {
    js("target[key] = value")
}

private fun Map<String, Any>.toJsRecord(): JsAny {
    val obj = newJsObject()
    for ((key, value) in this) {
        val jsValue: JsAny = when (value) {
            is String -> value.toJsString()
            is Int -> value.toDouble().toJsNumber()
            is Long -> value.toDouble().toJsNumber()
            is Double -> value.toJsNumber()
            is Float -> value.toDouble().toJsNumber()
            is Boolean -> value.toJsBoolean()
            else -> value.toString().toJsString()
        }
        setJsProperty(obj, key, jsValue)
    }
    return obj
}

internal actual class PlatformTrace actual constructor(name: String) {
    private val trace: JsPerformanceTrace? =
        FirebasePlatform.performance?.let { perf -> FirebasePerformanceModule.trace(perf, name) }

    actual fun start() {
        trace?.start()
    }

    actual fun stop() {
        trace?.stop()
    }

    actual fun putMetric(name: String, value: Long) {
        trace?.putMetric(name, value.toDouble())
    }

    actual fun incrementMetric(name: String, by: Long) {
        trace?.incrementMetric(name, by.toDouble())
    }

    actual fun putAttribute(name: String, value: String) {
        trace?.putAttribute(name, value)
    }

    actual fun removeAttribute(name: String) {
        trace?.removeAttribute(name)
    }
}

internal actual object FirebasePlatform {
    private var app: JsFirebaseApp? = null
    private var analytics: JsAnalytics? = null
    internal var performance: JsPerformance? = null
        private set

    actual fun initialize(webConfig: FirebaseWebConfig?) {
        if (app != null || webConfig == null) return
        val options = newFirebaseOptions().apply {
            apiKey = webConfig.apiKey
            authDomain = webConfig.authDomain
            projectId = webConfig.projectId
            storageBucket = webConfig.storageBucket
            messagingSenderId = webConfig.messagingSenderId
            appId = webConfig.appId
            measurementId = webConfig.measurementId
        }
        val initializedApp = FirebaseAppModule.initializeApp(options)
        app = initializedApp
        analytics = runCatching { FirebaseAnalyticsModule.getAnalytics(initializedApp) }.getOrNull()
        performance =
            runCatching { FirebasePerformanceModule.getPerformance(initializedApp) }.getOrNull()
    }

    actual fun setPerformanceCollectionEnabled(enabled: Boolean) {
        performance?.dataCollectionEnabled = enabled
    }

    actual fun logEvent(name: String, params: Map<String, Any>) {
        val instance = analytics ?: return
        val payload = if (params.isEmpty()) null else params.toJsRecord()
        FirebaseAnalyticsModule.logEvent(instance, name, payload)
    }

    actual fun setAnalyticsUserId(userId: String?) {
        val instance = analytics ?: return
        FirebaseAnalyticsModule.setUserId(instance, userId)
    }

    actual fun setUserProperty(name: String, value: String?) {
        val instance = analytics ?: return
        val record = newJsObject()
        setJsProperty(record, name, value?.toJsString())
        FirebaseAnalyticsModule.setUserProperties(instance, record)
    }

    actual fun setAnalyticsCollectionEnabled(enabled: Boolean) {
        val instance = analytics ?: return
        FirebaseAnalyticsModule.setAnalyticsCollectionEnabled(instance, enabled)
    }

    actual fun recordException(throwable: Throwable) {
        val description =
            "${throwable::class.simpleName ?: "Error"}: ${throwable.message.orEmpty()}"
        Console.error(description)
        logEvent(
            name = "exception",
            params = mapOf(
                "description" to description.take(100),
                "fatal" to false,
            ),
        )
    }

    actual fun log(message: String) = Unit

    actual fun setCrashlyticsUserId(userId: String) = Unit

    actual fun setCustomKey(key: String, value: String) = Unit

    actual fun setCustomKey(key: String, value: Boolean) = Unit

    actual fun setCustomKey(key: String, value: Int) = Unit

    actual fun setCustomKey(key: String, value: Long) = Unit

    actual fun setCustomKey(key: String, value: Double) = Unit

    actual fun setCrashlyticsCollectionEnabled(enabled: Boolean) = Unit
}
