package org.esncy.omnia.library.ui.testing

import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview

/**
 * Multi-preview annotation that renders a composable in both Light and Dark themes.
 */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", uiMode = AndroidUiModes.UI_MODE_NIGHT_YES, showBackground = true)
annotation class OmniaPreview