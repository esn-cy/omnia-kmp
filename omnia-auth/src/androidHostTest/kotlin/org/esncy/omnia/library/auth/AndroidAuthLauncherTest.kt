package org.esncy.omnia.library.auth

import android.app.Activity
import android.content.Intent
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AndroidAuthLauncherTest {
    @Test
    fun launchBrowserIsNoOpWhenActivityIsNullOrNotContext() {
        val nullLauncher = AuthLauncher(callbackScheme = "org.esncy.omnia", activity = null)
        nullLauncher.launchBrowser("https://portal.esncy.org/oauth/authorize")

        val nonContextLauncher =
            AuthLauncher(callbackScheme = "org.esncy.omnia", activity = "not-a-context")
        nonContextLauncher.launchBrowser("https://portal.esncy.org/oauth/authorize")
    }

    @Test
    fun launchBrowserStartsCustomTabsViewIntentWithTargetURL() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val targetURL = "https://portal.esncy.org/oauth/authorize?client_id=omnia"

        val launcher = AuthLauncher(
            callbackScheme = "org.esncy.omnia",
            activity = activity,
            onCodeReceived = {},
            onError = {},
        )
        launcher.launchBrowser(targetURL)

        val startedIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals(targetURL, startedIntent.dataString)
        assertNull(shadowOf(activity).nextStartedActivity)
    }
}
