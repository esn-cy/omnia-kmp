package org.esncy.omnia.library.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

actual class AuthLauncher actual constructor(
    callbackScheme: String,
    private val activity: Any?,
    onCodeReceived: ((String) -> Unit)?,
    onError: ((String) -> Unit)?,
) : AuthLauncherInterface {
    actual override fun launchBrowser(url: String) {
        val context = (activity as? Context) ?: return
        val intent = CustomTabsIntent.Builder().build()
        intent.launchUrl(context, Uri.parse(url))
    }
}
