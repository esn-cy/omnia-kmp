package org.esncy.omnia.library.core.updates

import android.app.Activity
import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.tasks.await
import org.esncy.omnia.library.core.platform.ContextProvider

internal var appUpdateManagerFactory: (Context) -> AppUpdateManager =
    AppUpdateManagerFactory::create

actual class UpdateChecker actual constructor() {
    actual suspend fun checkForUpdate(context: Any?): UpdateResult {
        val androidContext = (context as? Context) ?: ContextProvider.get()
        val appUpdateManager = appUpdateManagerFactory(androidContext)
        val info = appUpdateManager.appUpdateInfo.await()

        val isUpdateReady =
            info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

        return UpdateResult(
            isUpdateAvailable = isUpdateReady,
            updateInfo = info,
        )
    }

    actual fun startUpdateFlow(updateResult: UpdateResult, context: Any?) {
        val activity = context as? Activity ?: return
        val androidInfo = updateResult.updateInfo as? AppUpdateInfo ?: return
        val appUpdateManager = appUpdateManagerFactory(activity)

        appUpdateManager.startUpdateFlow(
            androidInfo,
            activity,
            AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE),
        )
    }
}
