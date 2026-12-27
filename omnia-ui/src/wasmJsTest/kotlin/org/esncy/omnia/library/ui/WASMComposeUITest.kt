package org.esncy.omnia.library.ui

import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

class WASMComposeUITest {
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
}
