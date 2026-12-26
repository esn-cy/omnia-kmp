package org.esncy.omnia.library.firebase

import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.perf.metrics.Trace
import com.google.firebase.perf.performance

internal actual class PlatformTrace actual constructor(name: String) {
    private val trace: Trace = Firebase.performance.newTrace(name)

    actual fun start() = trace.start()

    actual fun stop() = trace.stop()

    actual fun putMetric(name: String, value: Long) = trace.putMetric(name, value)

    actual fun incrementMetric(name: String, by: Long) = trace.incrementMetric(name, by)

    actual fun putAttribute(name: String, value: String) = trace.putAttribute(name, value)

    actual fun removeAttribute(name: String) = trace.removeAttribute(name)
}

internal actual object FirebasePlatform {
    actual fun initialize(webConfig: FirebaseWebConfig?) = Unit

    actual fun setPerformanceCollectionEnabled(enabled: Boolean) {
        Firebase.performance.isPerformanceCollectionEnabled = enabled
    }

    actual fun logEvent(name: String, params: Map<String, Any>) {
        val bundle = Bundle().apply {
            for ((key, value) in params) {
                when (value) {
                    is String -> putString(key, value)
                    is Int -> putLong(key, value.toLong())
                    is Long -> putLong(key, value)
                    is Double -> putDouble(key, value)
                    is Float -> putDouble(key, value.toDouble())
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
        }
        Firebase.analytics.logEvent(name, bundle)
    }

    actual fun setAnalyticsUserId(userId: String?) {
        Firebase.analytics.setUserId(userId)
    }

    actual fun setUserProperty(name: String, value: String?) {
        Firebase.analytics.setUserProperty(name, value)
    }

    actual fun setAnalyticsCollectionEnabled(enabled: Boolean) {
        Firebase.analytics.setAnalyticsCollectionEnabled(enabled)
    }

    actual fun recordException(throwable: Throwable) {
        Firebase.crashlytics.recordException(throwable)
    }

    actual fun log(message: String) {
        Firebase.crashlytics.log(message)
    }

    actual fun setCrashlyticsUserId(userId: String) {
        Firebase.crashlytics.setUserId(userId)
    }

    actual fun setCustomKey(key: String, value: String) {
        Firebase.crashlytics.setCustomKey(key, value)
    }

    actual fun setCustomKey(key: String, value: Boolean) {
        Firebase.crashlytics.setCustomKey(key, value)
    }

    actual fun setCustomKey(key: String, value: Int) {
        Firebase.crashlytics.setCustomKey(key, value)
    }

    actual fun setCustomKey(key: String, value: Long) {
        Firebase.crashlytics.setCustomKey(key, value)
    }

    actual fun setCustomKey(key: String, value: Double) {
        Firebase.crashlytics.setCustomKey(key, value)
    }

    actual fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        Firebase.crashlytics.isCrashlyticsCollectionEnabled = enabled
    }
}
