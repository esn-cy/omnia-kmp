package org.esncy.omnia.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.esncy.omnia.library.ui.components.BooleanTextToggle
import org.esncy.omnia.library.ui.components.DropdownSelector
import org.esncy.omnia.library.ui.components.DropdownSelectorPreview
import org.esncy.omnia.library.ui.components.QRCodeImage
import org.esncy.omnia.library.ui.components.QRCodeImagePreview
import org.esncy.omnia.library.ui.components.TextToggle
import org.esncy.omnia.library.ui.components.TextToggleOption
import org.esncy.omnia.library.ui.components.TextTogglePreview
import org.esncy.omnia.library.ui.navigation.AccountRailItem
import org.esncy.omnia.library.ui.navigation.AccountRailItemPreview
import org.esncy.omnia.library.ui.navigation.OmniaNavigationRail
import org.esncy.omnia.library.ui.navigation.OmniaNavigationRailPreview
import org.esncy.omnia.library.ui.navigation.PreviewDestinations
import org.esncy.omnia.library.ui.navigation.StepProgressIndicator
import org.esncy.omnia.library.ui.navigation.StepProgressIndicatorPreview
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.home_outlined
import org.esncy.omnia.library.ui.status.PreviewStatuses
import org.esncy.omnia.library.ui.status.Status
import org.esncy.omnia.library.ui.status.StatusIcons
import org.esncy.omnia.library.ui.status.StatusIconsPreview
import org.esncy.omnia.library.ui.status.StatusRows
import org.esncy.omnia.library.ui.status.StatusRowsPreview
import org.esncy.omnia.library.ui.theme.ContrastLevel
import org.esncy.omnia.library.ui.theme.LocalStatusColorScheme
import org.esncy.omnia.library.ui.theme.OmniaAppTheme
import org.esncy.omnia.library.ui.theme.darkStatusColorScheme
import org.esncy.omnia.library.ui.theme.lightStatusColorScheme
import org.esncy.omnia.library.ui.theme.statusColorScheme
import org.jetbrains.compose.resources.DrawableResource
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal object OmniaUITestSuite {
    fun verifyThemeSchemesAndContrastLevels(test: ComposeUiTest) = with(test) {
        var defaultStatusSuccess = Color.Unspecified
        var lightPrimary = Color.Unspecified
        var darkPrimary = Color.Unspecified
        var mediumLightPrimary = Color.Unspecified
        var mediumDarkPrimary = Color.Unspecified
        var highContrastLightPrimary = Color.Unspecified
        var highContrastDarkPrimary = Color.Unspecified
        var observedLightStatusSuccess = Color.Unspecified
        var observedDarkStatusSuccess = Color.Unspecified

        setContent {
            defaultStatusSuccess = LocalStatusColorScheme.current.success
            OmniaAppTheme(darkTheme = false, contrastLevel = ContrastLevel.Normal) {
                lightPrimary = MaterialTheme.colorScheme.primary
                observedLightStatusSuccess = MaterialTheme.statusColorScheme.success
            }
            OmniaAppTheme(darkTheme = true, contrastLevel = ContrastLevel.Normal) {
                darkPrimary = MaterialTheme.colorScheme.primary
                observedDarkStatusSuccess = MaterialTheme.statusColorScheme.success
            }
            OmniaAppTheme(darkTheme = false, contrastLevel = ContrastLevel.Medium) {
                mediumLightPrimary = MaterialTheme.colorScheme.primary
            }
            OmniaAppTheme(darkTheme = true, contrastLevel = ContrastLevel.Medium) {
                mediumDarkPrimary = MaterialTheme.colorScheme.primary
            }
            OmniaAppTheme(darkTheme = false, contrastLevel = ContrastLevel.High) {
                highContrastLightPrimary = MaterialTheme.colorScheme.primary
            }
            OmniaAppTheme(darkTheme = true, contrastLevel = ContrastLevel.High) {
                highContrastDarkPrimary = MaterialTheme.colorScheme.primary
            }
        }

        waitForIdle()
        assertEquals(lightStatusColorScheme.success, defaultStatusSuccess)
        assertNotEquals(lightPrimary, darkPrimary)
        assertNotEquals(lightPrimary, mediumLightPrimary)
        assertNotEquals(darkPrimary, mediumDarkPrimary)
        assertNotEquals(lightPrimary, highContrastLightPrimary)
        assertNotEquals(darkPrimary, highContrastDarkPrimary)
        assertEquals(lightStatusColorScheme.success, observedLightStatusSuccess)
        assertEquals(darkStatusColorScheme.success, observedDarkStatusSuccess)
    }

    fun verifyTextToggleAndBooleanToggle(test: ComposeUiTest) = with(test) {
        var boolChoice: Boolean? = null
        var strChoice: String? = null

        setContent {
            OmniaAppTheme(darkTheme = false) {
                Column {
                    BooleanTextToggle(
                        selected = boolChoice,
                        onValueChange = { boolChoice = it },
                    )
                    TextToggle(
                        options = listOf(
                            TextToggleOption("a", "Alpha"),
                            TextToggleOption("b", "Beta"),
                            TextToggleOption("c", "Gamma"),
                        ),
                        selectedOption = strChoice,
                        onOptionSelected = { strChoice = it },
                    )
                    TextToggle(
                        options = listOf(
                            TextToggleOption(
                                "only",
                                "Solo",
                                labelColor = Color.White
                            )
                        ),
                        selectedOption = "only",
                        onOptionSelected = {},
                    )
                }
            }
        }

        onNodeWithText("Solo").assertIsDisplayed()

        onNodeWithText("Yes").assertIsDisplayed().performClick()
        assertEquals(true, boolChoice)
        onNodeWithText("No").assertIsDisplayed().performClick()
        assertEquals(false, boolChoice)

        onNodeWithText("Beta").assertIsDisplayed().performClick()
        assertEquals("b", strChoice)
        onNodeWithText("Gamma").performClick()
        assertEquals("c", strChoice)
    }

    fun verifyDropdownSelectorSelectsOption(test: ComposeUiTest) = with(test) {
        var selected: Int? = null

        setContent {
            OmniaAppTheme(darkTheme = false) {
                var current by remember { mutableStateOf<Int?>(null) }
                DropdownSelector(
                    label = "Pick Number",
                    options = listOf(1, 2, 3),
                    selectedOption = current,
                    onOptionSelected = {
                        current = it
                        selected = it
                    },
                    optionLabel = { "Choice #$it" },
                )
            }
        }

        onNodeWithText("Pick Number").assertIsDisplayed().performClick()
        waitForIdle()

        onNodeWithText("Choice #2")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertEquals(2, selected)
        onNodeWithText("Choice #2").assertIsDisplayed()
    }

    fun verifyNavigationRailVisibilityEnabledAndFooter(test: ComposeUiTest) = with(test) {
        val clicked = mutableListOf<PreviewDestinations>()

        setContent {
            OmniaAppTheme(darkTheme = false) {
                OmniaNavigationRail(
                    destinations = PreviewDestinations.entries,
                    selectedDestination = PreviewDestinations.Home,
                    onDestinationSelected = { clicked += it },
                    isVisible = { it != PreviewDestinations.Settings },
                    isEnabled = { it != PreviewDestinations.Account },
                    footer = { Text("RailFooter") },
                )
            }
        }

        onNodeWithText("Home").assertIsDisplayed()
        onNodeWithText("Settings").assertDoesNotExist()
        onNodeWithText("RailFooter").assertIsDisplayed()

        // Clicking disabled Account should not fire callback
        onNodeWithText("Account").performClick()
        assertTrue(clicked.isEmpty())

        // Clicking enabled Home fires callback
        onNodeWithText("Home").performClick()
        assertEquals(listOf(PreviewDestinations.Home), clicked)
    }

    fun verifyAccountRailItemSignedOutAndSignedInFlows(test: ComposeUiTest) = with(test) {
        var loginClicks = 0
        var logoutClicks = 0
        var manageClicks = 0
        val userNameState = mutableStateOf<String?>(null)
        val isLoadingState = mutableStateOf(false)
        val errorState = mutableStateOf<String?>("Session expired")

        setContent {
            OmniaAppTheme(darkTheme = false) {
                AccountRailItem(
                    userName = userNameState.value,
                    subtitle = "Volunteer",
                    isLoading = isLoadingState.value,
                    errorMessage = errorState.value,
                    onLogin = { loginClicks++ },
                    onLogout = { logoutClicks++ },
                    onManageAccount = { manageClicks++ },
                )
            }
        }

        // Signed out + error message
        onNodeWithContentDescription("Account: Signed out").assertIsDisplayed().performClick()
        waitForIdle()
        onNodeWithText("Not signed in").assertIsDisplayed()
        onNodeWithText("Session expired").assertIsDisplayed()
        onNodeWithText("Login").assertIsDisplayed().performClick()
        assertEquals(1, loginClicks)

        // Loading state disables Login button
        isLoadingState.value = true
        waitForIdle()
        onNodeWithText("Loading...").assertIsDisplayed()
        onNodeWithText("Loading...").assertIsNotEnabled()

        // Transition to signed in -> displays initials, subtitle, Manage Account & Logout
        isLoadingState.value = false
        errorState.value = null
        userNameState.value = "John Smith"
        waitForIdle()

        onNodeWithText("JS").assertIsDisplayed()
        onNodeWithText("John Smith").assertIsDisplayed()
        onNodeWithText("Volunteer").assertIsDisplayed()
        onNodeWithText("Manage Account").assertIsDisplayed().performClick()
        waitForIdle()
        assertEquals(1, manageClicks)

        // Re-open and tap Logout -> triggers onLogout after popup dismissal finishes
        onNodeWithContentDescription("Account: John Smith").performClick()
        waitForIdle()
        onNodeWithText("Logout").assertIsDisplayed().performClick()
        waitForIdle()
        assertEquals(1, logoutClicks)
    }

    fun verifyStepProgressIndicatorRendersStepsAndHandlesEmpty(test: ComposeUiTest) = with(test) {
        val destinationsState = mutableStateOf<List<PreviewDestinations>>(emptyList())

        setContent {
            OmniaAppTheme(darkTheme = false) {
                Box(modifier = Modifier.size(320.dp, 80.dp)) {
                    StepProgressIndicator(
                        destinations = destinationsState.value,
                        currentDestination = PreviewDestinations.Settings,
                        isFinalSuccess = true,
                    )
                }
            }
        }
        onNodeWithContentDescription(PreviewDestinations.Home.contentDescription).assertDoesNotExist()

        destinationsState.value = PreviewDestinations.entries
        waitForIdle()
        onNodeWithContentDescription(PreviewDestinations.Home.contentDescription).assertIsDisplayed()
        onNodeWithContentDescription(PreviewDestinations.Account.contentDescription).assertIsDisplayed()
        onNodeWithContentDescription(PreviewDestinations.Settings.contentDescription).assertIsDisplayed()
    }

    fun verifyStatusRowsClickabilityAndDisplay(test: ComposeUiTest) = with(test) {
        val clicked = mutableListOf<PreviewStatuses>()

        setContent {
            OmniaAppTheme(darkTheme = false) {
                StatusRows(
                    statuses = listOf(
                        PreviewStatuses.SmallStatic,
                        PreviewStatuses.SmallClickable,
                        PreviewStatuses.LargeFlashing,
                    ),
                    showIcons = true,
                    disableFlashing = true,
                    onStatusClick = { clicked += it },
                )
            }
        }

        waitForIdle()
        onNodeWithText("2×2 Flash").assertIsDisplayed()
        onNodeWithText("Offline").assertIsDisplayed()
        onNodeWithText("1×1 Static").assertIsDisplayed()
        onNodeWithText("Online").assertIsDisplayed()
        onNodeWithText("1×1 Click").assertIsDisplayed()
        onNodeWithText("Available").assertIsDisplayed()

        // Non-clickable row ignores click
        onNodeWithText("1×1 Static").performClick()
        assertTrue(clicked.isEmpty())

        // Clickable row invokes callback
        onNodeWithText("1×1 Click").performClick()
        assertEquals(listOf(PreviewStatuses.SmallClickable), clicked)
    }

    fun verifyStatusIconsClickAndAutoHide(test: ComposeUiTest) = with(test) {
        val clicked = mutableListOf<PreviewStatuses>()
        val hidden = mutableListOf<PreviewStatuses>()

        mainClock.autoAdvance = false

        setContent {
            OmniaAppTheme(darkTheme = false) {
                StatusIcons(
                    statuses = listOf(
                        PreviewStatuses.SmallClickable,
                        PreviewStatuses.SmallStatic,
                    ),
                    modifier = Modifier.height(64.dp),
                    hideAfter = { status ->
                        if (status == PreviewStatuses.SmallStatic) 5.seconds else null
                    },
                    onStatusClick = { clicked += it },
                    onStatusHidden = { hidden += it },
                )
            }
        }

        mainClock.advanceTimeByFrame()

        onNodeWithContentDescription(PreviewStatuses.SmallClickable.contentDescription)
            .assertIsDisplayed()
            .performClick()
        assertEquals(listOf(PreviewStatuses.SmallClickable), clicked)

        onNodeWithContentDescription(PreviewStatuses.SmallStatic.contentDescription)
            .assertIsDisplayed()
            .performClick()
        // SmallStatic is not clickable so clicked list stays unchanged
        assertEquals(listOf(PreviewStatuses.SmallClickable), clicked)

        // Advance clock past hideAfter (5s) + dismiss fade (250ms)
        mainClock.advanceTimeBy(6_000L)
        mainClock.advanceTimeByFrame()

        assertEquals(listOf(PreviewStatuses.SmallStatic), hidden)
        onNodeWithContentDescription(PreviewStatuses.SmallStatic.contentDescription)
            .assertDoesNotExist()
        onNodeWithContentDescription(PreviewStatuses.SmallClickable.contentDescription)
            .assertIsDisplayed()
    }

    fun verifyQRCodeImageRenders(test: ComposeUiTest) = with(test) {
        setContent {
            OmniaAppTheme(darkTheme = false) {
                QRCodeImage(content = "https://esncy.org", modifier = Modifier.size(64.dp))
            }
        }
        onNodeWithContentDescription("QR Code").assertIsDisplayed()
    }

    fun verifyStatusRowsFlashingAndDynamicStatusIcons(test: ComposeUiTest) = with(test) {
        val minimalStatus = object : Status {
            override val label: String = "Minimal"
            override val icon: DrawableResource = Res.drawable.home_outlined
        }

        val dynamicStatuses = mutableStateOf<List<Status>>(listOf(PreviewStatuses.SmallStatic))
        val mounted = mutableStateOf(true)
        mainClock.autoAdvance = false

        setContent {
            OmniaAppTheme(darkTheme = false) {
                if (mounted.value) {
                    Column {
                        StatusRows(
                            statuses = listOf(minimalStatus),
                            showIcons = false,
                            disableFlashing = true,
                        )
                        StatusRows(
                            statuses = listOf(PreviewStatuses.WideFlashingClickable),
                            backgroundColor = Color.Magenta,
                            showIcons = true,
                            disableFlashing = false,
                            onStatusClick = {},
                        )
                        StatusIcons(
                            statuses = dynamicStatuses.value,
                            modifier = Modifier.height(64.dp),
                            hideAfter = { null },
                            onStatusClick = {},
                        )
                    }
                }
            }
        }

        mainClock.advanceTimeByFrame()
        onNodeWithText("Minimal").assertIsDisplayed()

        // Dynamically introduce higher-priority 2x2 flashing+clickable badge -> triggers Appearing, Expanding,
        // Settled, slide animation of SmallStatic, and 3-frame flash beats
        dynamicStatuses.value =
            listOf(PreviewStatuses.SmallStatic, PreviewStatuses.LargeFlashingClickable)
        mainClock.advanceTimeBy(1_600L)
        mainClock.advanceTimeBy(800L)
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription(PreviewStatuses.LargeFlashingClickable.contentDescription)
            .assertIsDisplayed()

        mounted.value = false
        mainClock.advanceTimeByFrame()
    }

    fun verifyRightAlignedAccountRailAndTopOnlyRail(test: ComposeUiTest) = with(test) {
        setContent {
            OmniaAppTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column {
                        OmniaNavigationRail(
                            destinations = listOf(PreviewDestinations.Home),
                            selectedDestination = PreviewDestinations.Home,
                            onDestinationSelected = {},
                            modifier = Modifier.height(140.dp),
                            footer = { Text("TopOnlyFooter") },
                        )
                        Box(modifier = Modifier.size(300.dp, 60.dp)) {
                            StepProgressIndicator(
                                destinations = PreviewDestinations.entries,
                                currentDestination = PreviewDestinations.Home,
                                isFinalSuccess = false,
                            )
                        }
                    }
                    AccountRailItem(
                        userName = "Elena",
                        avatarUrl = "invalid://avatar",
                        onLogin = {},
                        onLogout = {},
                        onManageAccount = null,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }

        waitForIdle()
        onNodeWithText("TopOnlyFooter").assertIsDisplayed()
        onNodeWithContentDescription("Account: Elena").performClick()
        waitForIdle()
        onNodeWithText("Elena").assertIsDisplayed()
    }

    fun verifyAllPreviewsRenderWithoutCrashing(test: ComposeUiTest) = with(test) {
        val activeIndex = mutableStateOf(0)
        mainClock.autoAdvance = false

        setContent {
            when (activeIndex.value) {
                0 -> DropdownSelectorPreview()
                1 -> QRCodeImagePreview()
                2 -> TextTogglePreview()
                3 -> OmniaNavigationRailPreview()
                4 -> StepProgressIndicatorPreview()
                5 -> AccountRailItemPreview()
                6 -> StatusIconsPreview()
                7 -> StatusRowsPreview()
            }
        }

        for (i in 0..7) {
            activeIndex.value = i
            Snapshot.sendApplyNotifications()
            mainClock.advanceTimeByFrame()
        }
        activeIndex.value = -1
        Snapshot.sendApplyNotifications()
        mainClock.advanceTimeByFrame()
    }
}
