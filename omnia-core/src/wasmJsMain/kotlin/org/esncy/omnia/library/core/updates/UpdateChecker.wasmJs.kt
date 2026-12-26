package org.esncy.omnia.library.core.updates

actual class UpdateChecker actual constructor() {
    actual suspend fun checkForUpdate(context: Any?): UpdateResult =
        UpdateResult(isUpdateAvailable = false)

    actual fun startUpdateFlow(
        updateResult: UpdateResult,
        context: Any?,
    ) = Unit
}
