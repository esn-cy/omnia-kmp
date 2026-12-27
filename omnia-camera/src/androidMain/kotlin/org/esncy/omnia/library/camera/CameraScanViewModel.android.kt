package org.esncy.omnia.library.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

actual class CameraScanViewModel actual constructor(
    private val onBarcodesScanned: (List<String>) -> Unit,
    formats: Set<BarcodeFormat>,
) : ViewModel() {
    private val _isPermissionGranted = MutableStateFlow(false)
    actual val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val _hasFlashUnit = MutableStateFlow(false)
    actual val hasFlashUnit: StateFlow<Boolean> = _hasFlashUnit.asStateFlow()

    private val _isFlashOn = MutableStateFlow(false)
    actual val isFlashOn: StateFlow<Boolean> = _isFlashOn.asStateFlow()

    private var cameraControl: CameraControl? = null

    private val barcodeScannerOptions = BarcodeScannerOptions.Builder()
        .apply {
            val resolved = formats.ifEmpty { BarcodeFormat.Default }.map { it.toAndroidFormat() }
            setBarcodeFormats(resolved.first(), *resolved.drop(1).toIntArray())
        }
        .build()
    private val barcodeScannerLazy = lazy { BarcodeScanning.getClient(barcodeScannerOptions) }
    private val barcodeScanner by barcodeScannerLazy

    private val barcodeExecutor = Executors.newSingleThreadExecutor()

    actual fun setupCamera(
        cameraProvider: Any?,
        lifecycleOwner: LifecycleOwner?,
        surfaceProvider: Any?,
    ) {
        val provider = cameraProvider as? ProcessCameraProvider ?: return
        val owner = lifecycleOwner ?: return
        val providerSurface = surfaceProvider as? Preview.SurfaceProvider ?: return

        val preview = Preview.Builder().build().also {
            it.surfaceProvider = providerSurface
        }
        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .build()
        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply {
                setAnalyzer(barcodeExecutor) { imageProxy ->
                    analyzeBarcode(imageProxy)
                }
            }

        try {
            provider.unbindAll()
            val camera = provider.bindToLifecycle(
                owner,
                cameraSelector,
                preview,
                imageAnalysis,
            )

            cameraControl = camera.cameraControl
            _isFlashOn.value = camera.cameraInfo.torchState.value == TorchState.ON
            _hasFlashUnit.value = camera.cameraInfo.hasFlashUnit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    actual fun onPermissionResult(granted: Boolean) {
        _isPermissionGranted.value = granted
    }

    actual fun toggleFlash() {
        val newState = !_isFlashOn.value
        _isFlashOn.value = newState
        cameraControl?.enableTorch(newState)
    }

    private var isScanning = false

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    actual fun analyzeBarcode(image: Any) {
        val imageProxy = image as ImageProxy

        if (isScanning) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            isScanning = true
            val inputImage =
                InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

            barcodeScanner.process(inputImage)
                .addOnSuccessListener(barcodeExecutor) { barcodes ->
                    val strings = barcodes.mapNotNull { it.rawValue }
                    if (strings.isNotEmpty()) {
                        onBarcodesScanned(strings)
                    }
                }
                .addOnFailureListener(barcodeExecutor) {
                    it.printStackTrace()
                }
                .addOnCompleteListener(barcodeExecutor) {
                    imageProxy.close()
                    isScanning = false
                }
        } else {
            imageProxy.close()
        }
    }

    override fun onCleared() {
        if (barcodeScannerLazy.isInitialized()) {
            barcodeScanner.close()
        }
        barcodeExecutor.shutdown()
    }
}

internal fun BarcodeFormat.toAndroidFormat(): Int = when (this) {
    BarcodeFormat.CODE_128 -> Barcode.FORMAT_CODE_128
    BarcodeFormat.QR_CODE -> Barcode.FORMAT_QR_CODE
    BarcodeFormat.AZTEC -> Barcode.FORMAT_AZTEC
    BarcodeFormat.EAN_13 -> Barcode.FORMAT_EAN_13
    BarcodeFormat.EAN_8 -> Barcode.FORMAT_EAN_8
    BarcodeFormat.PDF417 -> Barcode.FORMAT_PDF417
}

@Composable
actual fun CameraPermissionHandler(
    onPermissionGranted: @Composable () -> Unit,
    onPermissionDenied: @Composable () -> Unit,
) {
    if (LocalInspectionMode.current) {
        onPermissionDenied()
        return
    }

    val context = LocalContext.current
    fun isGranted(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    var hasCameraPermission by remember { mutableStateOf(isGranted()) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted },
    )

    LifecycleResumeEffect(Unit) {
        hasCameraPermission = isGranted()
        onPauseOrDispose {}
    }

    if (hasCameraPermission) {
        onPermissionGranted()
    } else {
        LaunchedEffect(Unit) {
            launcher.launch(Manifest.permission.CAMERA)
        }
        onPermissionDenied()
    }
}
