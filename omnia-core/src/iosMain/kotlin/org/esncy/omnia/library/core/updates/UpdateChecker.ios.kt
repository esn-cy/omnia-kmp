package org.esncy.omnia.library.core.updates

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSBundle
import platform.Foundation.NSJSONSerialization
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithURL
import platform.UIKit.UIApplication
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

actual class UpdateChecker actual constructor() {
    @OptIn(ExperimentalForeignApi::class)
    actual suspend fun checkForUpdate(context: Any?): UpdateResult =
        suspendCancellableCoroutine { continuation ->
            val bundleId = NSBundle.mainBundle.bundleIdentifier
            val currentVersion =
                NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String

            if (bundleId == null || currentVersion == null) {
                continuation.resumeWithException(
                    IllegalStateException("Could not determine App Bundle ID or Version.")
                )
                return@suspendCancellableCoroutine
            }

            val url = NSURL(string = "https://itunes.apple.com/lookup?bundleId=$bundleId")
            val task = NSURLSession.sharedSession.dataTaskWithURL(url) { data, _, error ->
                if (error != null) {
                    continuation.resumeWithException(Exception(error.localizedDescription))
                    return@dataTaskWithURL
                }
                if (data == null) {
                    continuation.resumeWithException(Exception("No data received from App Store."))
                    return@dataTaskWithURL
                }

                try {
                    val json =
                        NSJSONSerialization.JSONObjectWithData(data, 0u, null) as? Map<*, *>
                    val results = json?.get("results") as? List<*>
                    val appInfo = results?.firstOrNull() as? Map<*, *>

                    val storeVersion = appInfo?.get("version") as? String
                    val trackViewUrl = appInfo?.get("trackViewUrl") as? String

                    if (storeVersion != null && trackViewUrl != null) {
                        continuation.resume(
                            UpdateResult(
                                isUpdateAvailable = isNewerVersion(currentVersion, storeVersion),
                                updateInfo = trackViewUrl,
                            )
                        )
                    } else {
                        continuation.resume(UpdateResult(isUpdateAvailable = false))
                    }
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            }

            continuation.invokeOnCancellation { task.cancel() }
            task.resume()
        }

    actual fun startUpdateFlow(updateResult: UpdateResult, context: Any?) {
        val urlString = updateResult.updateInfo as? String ?: return
        val url = NSURL(string = urlString)

        if (UIApplication.sharedApplication.canOpenURL(url)) {
            UIApplication.sharedApplication.openURL(
                url = url,
                options = emptyMap<Any?, Any>(),
                completionHandler = null,
            )
        }
    }

    private fun isNewerVersion(current: String, store: String): Boolean {
        val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val storeParts = store.split(".").map { it.toIntOrNull() ?: 0 }

        val length = maxOf(currentParts.size, storeParts.size)
        for (i in 0 until length) {
            val c = currentParts.getOrElse(i) { 0 }
            val s = storeParts.getOrElse(i) { 0 }
            if (s > c) return true
            if (s < c) return false
        }
        return false
    }
}
