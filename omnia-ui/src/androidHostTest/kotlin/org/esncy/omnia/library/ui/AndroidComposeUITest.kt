package org.esncy.omnia.library.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.v2.runComposeUiTest
import org.esncy.omnia.library.ui.platform.getPlatformContext
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AndroidComposeUITest {
    @Test
    fun themeSchemesAndContrastLevels() = runComposeUiTest {
        OmniaUITestSuite.verifyThemeSchemesAndContrastLevels(this)
    }

    @Test
    fun textToggleAndBooleanToggle() = runComposeUiTest {
        OmniaUITestSuite.verifyTextToggleAndBooleanToggle(this)
    }

    @Test
    fun dropdownSelectorSelectsOption() = runComposeUiTest {
        OmniaUITestSuite.verifyDropdownSelectorSelectsOption(this)
    }

    @Test
    fun navigationRailVisibilityEnabledAndFooter() = runComposeUiTest {
        OmniaUITestSuite.verifyNavigationRailVisibilityEnabledAndFooter(this)
    }

    @Test
    fun accountRailItemSignedOutAndSignedInFlows() = runComposeUiTest {
        OmniaUITestSuite.verifyAccountRailItemSignedOutAndSignedInFlows(this)
    }

    @Test
    fun stepProgressIndicatorRendersStepsAndHandlesEmpty() = runComposeUiTest {
        OmniaUITestSuite.verifyStepProgressIndicatorRendersStepsAndHandlesEmpty(this)
    }

    @Test
    fun statusRowsClickabilityAndDisplay() = runComposeUiTest {
        OmniaUITestSuite.verifyStatusRowsClickabilityAndDisplay(this)
    }

    @Test
    fun statusIconsClickAndAutoHide() = runComposeUiTest {
        OmniaUITestSuite.verifyStatusIconsClickAndAutoHide(this)
    }

    @Test
    fun qrCodeImageRenders() = runComposeUiTest {
        OmniaUITestSuite.verifyQRCodeImageRenders(this)
    }

    @Test
    fun statusRowsFlashingAndDynamicStatusIcons() = runComposeUiTest {
        OmniaUITestSuite.verifyStatusRowsFlashingAndDynamicStatusIcons(this)
    }

    @Test
    fun rightAlignedAccountRailAndTopOnlyRail() = runComposeUiTest {
        OmniaUITestSuite.verifyRightAlignedAccountRailAndTopOnlyRail(this)
    }

    @Test
    fun allPreviewsRenderWithoutCrashing() = runComposeUiTest {
        OmniaUITestSuite.verifyAllPreviewsRenderWithoutCrashing(this)
    }

    @Test
    fun platformContextUnwrapsActivityAndFallsBackToApplicationContext() = runComposeUiTest {
        var directResult: Any? = null
        var wrappedResult: Any? = null
        var appResult: Any? = null
        lateinit var appContext: Context

        setContent {
            val current = LocalContext.current
            appContext = current.applicationContext
            directResult = getPlatformContext()
            CompositionLocalProvider(LocalContext provides ContextWrapper(current)) {
                wrappedResult = getPlatformContext()
            }
            CompositionLocalProvider(LocalContext provides appContext) {
                appResult = getPlatformContext()
            }
        }

        waitForIdle()
        assertIs<Activity>(directResult)
        assertSame(directResult, wrappedResult)
        assertSame(appContext, appResult)
    }
}
