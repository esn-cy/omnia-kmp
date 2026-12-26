package org.esncy.omnia.library.ui.platform

import androidx.compose.runtime.Composable

/**
 * Returns the active platform context (`Activity` or `Context` on Android, `null` on iOS and `wasmJs`)
 * for launching platform UI flows such as Google Play In-App Updates or Custom Tabs.
 */
@Composable
expect fun getPlatformContext(): Any?
