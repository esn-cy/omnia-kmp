@file:OptIn(ExperimentalForeignApi::class)

package org.esncy.omnia.library.firebase

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSError
import platform.Foundation.NSLocalizedDescriptionKey
import swiftPMImport.org.esncy.omnia.library.omnia.firebase.FIRAnalytics
import swiftPMImport.org.esncy.omnia.library.omnia.firebase.FIRApp
import swiftPMImport.org.esncy.omnia.library.omnia.firebase.FIRCrashlytics
import swiftPMImport.org.esncy.omnia.library.omnia.firebase.FIRPerformance
import swiftPMImport.org.esncy.omnia.library.omnia.firebase.FIRTrace

internal actual class PlatformTrace actual constructor(name: String) {
    private val trace: FIRTrace? = FIRPerformance.sharedInstance().traceWithName(name)

    actual fun start() {
        trace?.start()
    }

    actual fun stop() {
        trace?.stop()
    }

    actual fun putMetric(name: String, value: Long) {
        trace?.setIntValue(value, forMetric = name)
    }

    actual fun incrementMetric(name: String, by: Long) {
        trace?.incrementMetric(name, byInt = by)
    }

    actual fun putAttribute(name: String, value: String) {
        trace?.setValue(value, forAttribute = name)
    }

    actual fun removeAttribute(name: String) {
        trace?.removeAttribute(name)
    }
}

internal actual object FirebasePlatform {
    actual fun initialize(webConfig: FirebaseWebConfig?) {
        if (FIRApp.defaultApp() == null) {
            FIRApp.configure()
        }
    }

    actual fun setPerformanceCollectionEnabled(enabled: Boolean) {
        FIRPerformance.sharedInstance().setDataCollectionEnabled(enabled)
    }

    actual fun logEvent(name: String, params: Map<String, Any>) {
        val parameters: Map<Any?, *>? = if (params.isEmpty()) {
            null
        } else {
            params.mapValues { [_, value] ->
                when (value) {
                    is String, is Int, is Long, is Double, is Float, is Boolean -> value
                    else -> value.toString()
                }
            }
        }
        FIRAnalytics.logEventWithName(name, parameters = parameters)
    }

    actual fun setAnalyticsUserId(userId: String?) {
        FIRAnalytics.setUserID(userId)
    }

    actual fun setUserProperty(name: String, value: String?) {
        FIRAnalytics.setUserPropertyString(value, forName = name)
    }

    actual fun setAnalyticsCollectionEnabled(enabled: Boolean) {
        FIRAnalytics.setAnalyticsCollectionEnabled(enabled)
    }

    actual fun recordException(throwable: Throwable) {
        val domain = throwable::class.qualifiedName ?: "org.esncy.omnia.library.firebase"
        val description = throwable.message ?: throwable.toString()
        val nsError = NSError.errorWithDomain(
            domain = domain,
            code = -1,
            userInfo = mapOf(
                NSLocalizedDescriptionKey to description,
                "stackTrace" to throwable.stackTraceToString(),
            ),
        )
        FIRCrashlytics.crashlytics().recordError(nsError)
    }

    actual fun log(message: String) {
        FIRCrashlytics.crashlytics().log(message)
    }

    actual fun setCrashlyticsUserId(userId: String) {
        FIRCrashlytics.crashlytics().setUserID(userId.ifEmpty { null })
    }

    actual fun setCustomKey(key: String, value: String) {
        FIRCrashlytics.crashlytics().setCustomValue(value, forKey = key)
    }

    actual fun setCustomKey(key: String, value: Boolean) {
        FIRCrashlytics.crashlytics().setCustomValue(value, forKey = key)
    }

    actual fun setCustomKey(key: String, value: Int) {
        FIRCrashlytics.crashlytics().setCustomValue(value, forKey = key)
    }

    actual fun setCustomKey(key: String, value: Long) {
        FIRCrashlytics.crashlytics().setCustomValue(value, forKey = key)
    }

    actual fun setCustomKey(key: String, value: Double) {
        FIRCrashlytics.crashlytics().setCustomValue(value, forKey = key)
    }

    actual fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        FIRCrashlytics.crashlytics().setCrashlyticsCollectionEnabled(enabled)
    }
}
