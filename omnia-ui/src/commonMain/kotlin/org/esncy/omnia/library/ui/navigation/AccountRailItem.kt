package org.esncy.omnia.library.ui.navigation

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil3.compose.AsyncImage
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.account_outlined
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.jetbrains.compose.resources.vectorResource

/**
 * Circular account trigger designed for [OmniaNavigationRail]'s `footer` slot.
 *
 * Displays an optional circular avatar image (via Coil), user initials when signed in without an
 * image, or an account icon when signed out. Tapping opens an anchored bubble popup that
 * automatically positions itself to the right or left of the rail depending on which side of the
 * screen the rail is placed on, offering login, logout, user details, and an optional account
 * management action.
 *
 * @param userName Signed-in user's display name, or `null` when signed out.
 * @param onLogin Invoked when the user taps the Login button.
 * @param onLogout Invoked when the user taps the Logout button.
 * @param modifier Modifier applied to the circular rail item container.
 * @param avatarUrl Optional profile image URL rendered inside the circular avatar.
 * @param subtitle Optional secondary line shown under [userName] in the popup (e.g. email or role).
 * @param isLoading When `true`, displays a loading indicator instead of login/logout actions.
 * @param errorMessage Optional error text displayed inside the popup.
 * @param onManageAccount Optional callback for a "Manage Account" button (omitted when `null`).
 */
@Composable
fun AccountRailItem(
    userName: String?,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    subtitle: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onManageAccount: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var pendingLogout by remember { mutableStateOf(false) }
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded

    LaunchedEffect(expandedState.isIdle, expandedState.currentState, pendingLogout) {
        if (pendingLogout && expandedState.isIdle && !expandedState.currentState) {
            pendingLogout = false
            onLogout()
        }
    }

    var opensToRight by remember { mutableStateOf(true) }
    val density = LocalDensity.current

    val railClearancePx = with(density) { 28.dp.roundToPx() }

    val shadowPadding = 12.dp
    val shadowPaddingPx = with(density) { shadowPadding.roundToPx() }

    val railBottomOffsetPx = with(density) { 8.dp.roundToPx() }
    val screenMarginPx = with(density) { 8.dp.roundToPx() }

    val positionProvider =
        remember(railClearancePx, shadowPaddingPx, railBottomOffsetPx, screenMarginPx) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize,
                ): IntOffset {
                    val spaceRight = windowSize.width - anchorBounds.right
                    val spaceLeft = anchorBounds.left
                    val placeRight = spaceRight >= spaceLeft
                    opensToRight = placeRight

                    val x = if (placeRight) {
                        (anchorBounds.right + railClearancePx - shadowPaddingPx)
                            .coerceAtMost(
                                (windowSize.width - popupContentSize.width - screenMarginPx)
                                    .coerceAtLeast(screenMarginPx)
                            )
                    } else {
                        (anchorBounds.left - popupContentSize.width - railClearancePx + shadowPaddingPx)
                            .coerceAtLeast(screenMarginPx)
                    }

                    val y =
                        (anchorBounds.bottom + railBottomOffsetPx + shadowPaddingPx - popupContentSize.height)
                            .coerceAtLeast(screenMarginPx)

                    return IntOffset(x, y)
                }
            }
        }

    val isLoggedIn = !userName.isNullOrBlank()
    val triggerDescription = if (isLoggedIn) "Account: $userName" else "Account: Signed out"
    var avatarLoaded by remember(avatarUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .semantics { contentDescription = triggerDescription },
            shape = CircleShape,
            color = if (isLoggedIn && !avatarLoaded) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            contentColor = if (isLoggedIn && !avatarLoaded) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            border = if (expanded) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(role = Role.Button) { expanded = !expanded },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }

                    isLoggedIn -> {
                        if (!avatarLoaded) {
                            Text(
                                text = initialsFromName(userName),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onSuccess = { avatarLoaded = true },
                                onError = { avatarLoaded = false },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                    }

                    else -> {
                        Icon(
                            imageVector = vectorResource(Res.drawable.account_outlined),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        if (expandedState.currentState || expandedState.targetState) {
            val transition = rememberTransition(expandedState, label = "accountBubble")
            val scale by transition.animateFloat(
                transitionSpec = { tween(durationMillis = 180) },
                label = "bubbleScale",
            ) { isVisible -> if (isVisible) 1f else 0.85f }
            val alpha by transition.animateFloat(
                transitionSpec = { tween(durationMillis = 150) },
                label = "bubbleAlpha",
            ) { isVisible -> if (isVisible) 1f else 0f }

            val bubbleShape = RoundedCornerShape(16.dp)
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Box(modifier = Modifier.padding(shadowPadding)) {
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 210.dp, max = 260.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = if (opensToRight) 0f else 1f,
                                    pivotFractionY = 1f,
                                )
                                shadowElevation = 6.dp.toPx() * alpha
                                shape = bubbleShape
                                clip = true
                            },
                        shape = bubbleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (isLoggedIn) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                HorizontalDivider()

                                Column {
                                    if (onManageAccount != null) {
                                        OutlinedButton(
                                            onClick = {
                                                expanded = false
                                                onManageAccount()
                                            },
                                            enabled = !isLoading,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("Manage Account")
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            pendingLogout = true
                                            expanded = false
                                        },
                                        enabled = !isLoading,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Logout")
                                    }
                                }
                            } else {
                                Text(
                                    text = "Not signed in",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                if (!errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                Button(
                                    onClick = onLogin,
                                    enabled = !isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (isLoading) "Loading..." else "Login")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun initialsFromName(name: String): String =
    name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }

@OmniaPreview
@Composable
internal fun AccountRailItemPreview() {
    var selectedDestination by remember { mutableStateOf(PreviewDestinations.Home) }
    var userName by remember { mutableStateOf<String?>("John Smith") }

    PreviewContainer {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OmniaNavigationRail(
                destinations = PreviewDestinations.entries,
                selectedDestination = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                footer = {
                    AccountRailItem(
                        userName = userName,
                        subtitle = "Volunteer",
                        onLogin = { userName = "John Smith" },
                        onLogout = { userName = null },
                        avatarUrl = "https://www.w3.org/Graphics/PNG/alphatest.png",
                        onManageAccount = {},
                    )
                },
            )

            OmniaNavigationRail(
                destinations = PreviewDestinations.entries,
                selectedDestination = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                footer = {
                    AccountRailItem(
                        userName = userName,
                        subtitle = "Volunteer",
                        onLogin = { userName = "John Smith" },
                        onLogout = { userName = null },
                        onManageAccount = {},
                    )
                },
            )
        }
    }
}
