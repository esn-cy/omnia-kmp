package org.esncy.omnia.library.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Live camera preview composable wired to [cameraScanViewModel] for continuous barcode/QR scanning.
 *
 * Wrap this composable inside [CameraPermissionHandler] to ensure camera access is granted before
 * binding the camera.
 *
 * @param cameraScanViewModel ViewModel owning the camera session, torch state, and scan callback.
 * @param modifier Modifier applied to the camera preview surface.
 */
@Composable
expect fun CameraScanner(
    cameraScanViewModel: CameraScanViewModel,
    modifier: Modifier = Modifier,
)
