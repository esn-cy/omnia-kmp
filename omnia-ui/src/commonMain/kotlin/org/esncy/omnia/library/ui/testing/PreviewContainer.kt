package org.esncy.omnia.library.ui.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.esncy.omnia.library.ui.theme.OmniaAppTheme

/**
 * Standard preview wrapper that applies [OmniaAppTheme], a full-screen [Surface], safe-drawing
 * window insets, and centered padding for both IDE previews and on-device preview deploys.
 *
 * @param content Composable preview body to render.
 */
@Composable
internal fun PreviewContainer(
    content: @Composable () -> Unit,
) {
    OmniaAppTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}