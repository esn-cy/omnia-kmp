package org.esncy.omnia.library.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import cnames.structs.opaqueCMSampleBuffer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoDataOutput
import platform.AVFoundation.AVCaptureVideoDataOutputSampleBufferDelegateProtocol
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.hasTorch
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreMedia.CMSampleBufferRef
import platform.CoreVideo.kCVPixelFormatType_32BGRA
import platform.UIKit.UIImageOrientation
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcode
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormat
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatAztec
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatCode128
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatEAN13
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatEAN8
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatPDF417
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeFormatQRCode
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeScanner
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKBarcodeScannerOptions
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKCompatibleImageProtocol
import swiftPMImport.org.esncy.omnia.library.omnia.camera.MLKVisionImage
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi

@Composable
actual fun CameraPermissionHandler(
    onPermissionGranted: @Composable () -> Unit,
    onPermissionDenied: @Composable () -> Unit,
) {
    var hasCameraPermission by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> hasCameraPermission = true
            AVAuthorizationStatusNotDetermined -> {
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        hasCameraPermission = granted
                    }
                }
            }

            else -> hasCameraPermission = false
        }
    }

    if (hasCameraPermission) {
        onPermissionGranted()
    } else {
        onPermissionDenied()
    }
}

internal object SharedCameraSession {
    val captureSession = AVCaptureSession()

    val previewLayer = AVCaptureVideoPreviewLayer(session = captureSession).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }

    var activeSubscribers = 0
}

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

    val captureSession: AVCaptureSession
        get() = SharedCameraSession.captureSession

    @OptIn(ExperimentalForeignApi::class)
    private val cameraDelegate =
        object : NSObject(), AVCaptureVideoDataOutputSampleBufferDelegateProtocol {
            override fun captureOutput(
                output: AVCaptureOutput,
                didOutputSampleBuffer: CMSampleBufferRef?,
                fromConnection: AVCaptureConnection,
            ) {
                didOutputSampleBuffer?.let { analyzeBarcode(it) }
            }
        }

    private val cameraQueue = dispatch_queue_create("org.esncy.omnia.library.camera", null)

    init {
        val status = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
        _isPermissionGranted.value = (status == AVAuthorizationStatusAuthorized)

        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
        _hasFlashUnit.value = device?.hasTorch == true
    }

    @OptIn(ExperimentalForeignApi::class)
    private val barcodeScannerOptions = MLKBarcodeScannerOptions(
        formats = formats
            .ifEmpty { BarcodeFormat.Default }
            .fold(0L) { acc, format -> acc or format.toIosFormat() }
    )

    @OptIn(ExperimentalForeignApi::class)
    private val barcodeScanner =
        MLKBarcodeScanner.barcodeScannerWithOptions(barcodeScannerOptions)

    @OptIn(ExperimentalForeignApi::class)
    actual fun setupCamera(
        cameraProvider: Any?,
        lifecycleOwner: LifecycleOwner?,
        surfaceProvider: Any?,
    ) {
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) {
            SharedCameraSession.activeSubscribers++

            if (captureSession.inputs.isNotEmpty()) {
                val videoOutput = captureSession.outputs.firstOrNull() as? AVCaptureVideoDataOutput
                videoOutput?.setSampleBufferDelegate(cameraDelegate, cameraQueue)
                if (!captureSession.running) {
                    captureSession.startRunning()
                }
                return@dispatch_async
            }

            captureSession.beginConfiguration()

            val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
            if (device == null) {
                SharedCameraSession.activeSubscribers--
                return@dispatch_async
            }

            val input = AVCaptureDeviceInput.deviceInputWithDevice(device, null)
            if (input == null) {
                SharedCameraSession.activeSubscribers--
                return@dispatch_async
            }

            if (captureSession.canAddInput(input)) {
                captureSession.addInput(input)
            } else {
                SharedCameraSession.activeSubscribers--
                return@dispatch_async
            }

            val videoOutput = AVCaptureVideoDataOutput().apply {
                videoSettings = mapOf("PixelFormatType" to kCVPixelFormatType_32BGRA)
                alwaysDiscardsLateVideoFrames = true
                setSampleBufferDelegate(cameraDelegate, cameraQueue)
            }

            if (captureSession.canAddOutput(videoOutput)) {
                captureSession.addOutput(videoOutput)
            } else {
                SharedCameraSession.activeSubscribers--
                return@dispatch_async
            }

            captureSession.commitConfiguration()
            captureSession.startRunning()
        }
    }

    internal fun stopCamera() {
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) {
            SharedCameraSession.activeSubscribers--
            if (SharedCameraSession.activeSubscribers <= 0) {
                SharedCameraSession.activeSubscribers = 0
                captureSession.stopRunning()
            }
        }
    }

    actual fun onPermissionResult(granted: Boolean) {
        _isPermissionGranted.value = granted
    }

    actual fun toggleFlash() {
        _isFlashOn.value = !_isFlashOn.value
    }

    @OptIn(ExperimentalForeignApi::class, NativeRuntimeApi::class)
    actual fun analyzeBarcode(image: Any) {
        @Suppress("UNCHECKED_CAST")
        val visionImage = MLKVisionImage(image as CPointer<opaqueCMSampleBuffer>?)
        visionImage.orientation = UIImageOrientation.UIImageOrientationRight

        barcodeScanner.processImage(visionImage as MLKCompatibleImageProtocol) { barcodes, error ->
            if (error != null) return@processImage

            if (!barcodes.isNullOrEmpty()) {
                val results = barcodes.mapNotNull { (it as? MLKBarcode)?.rawValue }
                if (results.isNotEmpty()) {
                    onBarcodesScanned(results)
                }
            }
            GC.collect()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun BarcodeFormat.toIosFormat(): MLKBarcodeFormat = when (this) {
    BarcodeFormat.CODE_128 -> MLKBarcodeFormatCode128
    BarcodeFormat.QR_CODE -> MLKBarcodeFormatQRCode
    BarcodeFormat.AZTEC -> MLKBarcodeFormatAztec
    BarcodeFormat.EAN_13 -> MLKBarcodeFormatEAN13
    BarcodeFormat.EAN_8 -> MLKBarcodeFormatEAN8
    BarcodeFormat.PDF417 -> MLKBarcodeFormatPDF417
}
