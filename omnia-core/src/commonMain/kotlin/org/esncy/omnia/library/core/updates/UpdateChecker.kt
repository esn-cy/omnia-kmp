package org.esncy.omnia.library.core.updates

/**
 * Result of checking for an available app store update.
 *
 * @param isUpdateAvailable Whether a newer version is available to install.
 * @param updateInfo Opaque platform-specific payload (`AppUpdateInfo` on Android, App Store URL on iOS).
 */
data class UpdateResult(
    val isUpdateAvailable: Boolean,
    val updateInfo: Any? = null,
)

/**
 * Platform-specific app update checker and installer flow launcher.
 *
 * Uses Google Play In-App Updates on Android, iTunes App Store lookup on iOS,
 * and a no-op implementation on `wasmJs` (always reporting `isUpdateAvailable = false`).
 */
expect class UpdateChecker() {
    /**
     * Queries the platform store to check whether an app update is available.
     *
     * @param context Android `Context` (unused on iOS and `wasmJs`).
     */
    suspend fun checkForUpdate(context: Any?): UpdateResult

    /**
     * Launches the platform update flow for a previously retrieved [UpdateResult].
     *
     * @param updateResult Result returned by [checkForUpdate].
     * @param context Android `Activity` (unused on iOS and `wasmJs`).
     */
    fun startUpdateFlow(updateResult: UpdateResult, context: Any?)
}
