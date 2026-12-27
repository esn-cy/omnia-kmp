package org.esncy.omnia.library.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import coil3.compose.AsyncImage
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import qrcode.QRCode

/**
 * Renders [content] as a square QR code image using `qrcode-kotlin` and Coil.
 *
 * @param content Payload string encoded into the QR code.
 * @param modifier Modifier applied to the rendered image.
 * @param color Foreground colour of the QR code modules. Defaults to [MaterialTheme.colorScheme]'s `onSurface`.
 * @param contentDescription Accessibility description for the QR code image.
 */
@Composable
fun QRCodeImage(
    content: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String = "QR Code"
) {
    val image = QRCode
        .ofSquares()
        .withColor(color.toArgb())
        .build(content)
        .renderToBytes()

    AsyncImage(
        model = image,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

@OmniaPreview
@Composable
internal fun QRCodeImagePreview() {
    PreviewContainer {
        QRCodeImage("Preview")
    }
}