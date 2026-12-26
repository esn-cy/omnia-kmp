package org.esncy.omnia.library.camera

import androidx.compose.runtime.Composable
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

/**
 * Requests camera permission if needed and renders either [onPermissionGranted] or
 * [onPermissionDenied] depending on the current authorisation state.
 *
 * @param onPermissionGranted Content displayed when camera access is authorised.
 * @param onPermissionDenied Content displayed while permission is pending or denied.
 */
@Composable
expect fun CameraPermissionHandler(
    onPermissionGranted: @Composable () -> Unit,
    onPermissionDenied: @Composable () -> Unit,
)

/**
 * Shared [ViewModel] managing camera session setup, torch/flash control, and MLKit barcode
 * detection across Android (CameraX) and iOS (AVFoundation).
 *
 * @param onBarcodesScanned Callback invoked with the raw string values of detected barcodes.
 * @param formats Symbologies to detect. Defaults to [BarcodeFormat.Default].
 */
expect class CameraScanViewModel(
    onBarcodesScanned: (List<String>) -> Unit,
    formats: Set<BarcodeFormat> = BarcodeFormat.Default,
) : ViewModel {
    /** Whether camera permission is currently granted. */
    val isPermissionGranted: StateFlow<Boolean>

    /** Whether the active back camera exposes a torch/flash unit. */
    val hasFlashUnit: StateFlow<Boolean>

    /** Whether the torch/flash is currently enabled. */
    val isFlashOn: StateFlow<Boolean>

    /**
     * Binds and starts the camera preview and frame analysis pipeline.
     */
    fun setupCamera(
        cameraProvider: Any? = null,
        lifecycleOwner: LifecycleOwner? = null,
        surfaceProvider: Any? = null,
    )

    /** Updates [isPermissionGranted] from an external permission callback. */
    fun onPermissionResult(granted: Boolean)

    /** Toggles the camera torch/flash on or off. */
    fun toggleFlash()

    /** Runs MLKit barcode analysis on a platform frame (`ImageProxy` on Android, `CMSampleBufferRef` on iOS). */
    fun analyzeBarcode(image: Any)
}
