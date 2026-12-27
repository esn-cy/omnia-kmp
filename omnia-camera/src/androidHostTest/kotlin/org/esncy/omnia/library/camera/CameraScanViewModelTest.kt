package org.esncy.omnia.library.camera

import android.Manifest
import android.app.Application
import android.media.Image
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.common.util.concurrent.ListenableFuture
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.Executor
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CameraScanViewModelTest {
    @AfterTest
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun barcodeFormatMapsEverySymbologyToMLKitConstant() {
        assertEquals(Barcode.FORMAT_CODE_128, BarcodeFormat.CODE_128.toAndroidFormat())
        assertEquals(Barcode.FORMAT_QR_CODE, BarcodeFormat.QR_CODE.toAndroidFormat())
        assertEquals(Barcode.FORMAT_AZTEC, BarcodeFormat.AZTEC.toAndroidFormat())
        assertEquals(Barcode.FORMAT_EAN_13, BarcodeFormat.EAN_13.toAndroidFormat())
        assertEquals(Barcode.FORMAT_EAN_8, BarcodeFormat.EAN_8.toAndroidFormat())
        assertEquals(Barcode.FORMAT_PDF417, BarcodeFormat.PDF417.toAndroidFormat())
    }

    @Test
    fun initialStatePermissionAndFlashToggleBehaveCorrectly() {
        val vm = CameraScanViewModel(onBarcodesScanned = {})
        assertFalse(vm.isPermissionGranted.value)
        assertFalse(vm.hasFlashUnit.value)
        assertFalse(vm.isFlashOn.value)

        vm.onPermissionResult(true)
        assertTrue(vm.isPermissionGranted.value)

        vm.onPermissionResult(false)
        assertFalse(vm.isPermissionGranted.value)

        vm.toggleFlash()
        assertTrue(vm.isFlashOn.value)

        vm.toggleFlash()
        assertFalse(vm.isFlashOn.value)

        // Calling setupCamera with null/invalid params should be a safe no-op
        vm.setupCamera(cameraProvider = null, lifecycleOwner = null, surfaceProvider = null)
        assertFalse(vm.hasFlashUnit.value)
    }

    @Test
    fun setupCameraBindsLifecycleSyncsTorchStateAndHandlesExceptions() {
        val provider = mockk<ProcessCameraProvider>(relaxed = true)
        val owner = mockk<LifecycleOwner>(relaxed = true)
        val surfaceProvider = mockk<Preview.SurfaceProvider>(relaxed = true)
        val camera = mockk<Camera>(relaxed = true)
        val cameraControl = mockk<CameraControl>(relaxed = true)
        val cameraInfo = mockk<CameraInfo>(relaxed = true)

        every { camera.cameraControl } returns cameraControl
        every { camera.cameraInfo } returns cameraInfo
        every { cameraInfo.torchState } returns MutableLiveData(TorchState.ON)
        every { cameraInfo.hasFlashUnit() } returns true
        every { provider.bindToLifecycle(owner, any(), any(), any()) } returns camera

        val vm = CameraScanViewModel(onBarcodesScanned = {})
        vm.setupCamera(provider, owner, surfaceProvider)

        assertTrue(vm.isFlashOn.value)
        assertTrue(vm.hasFlashUnit.value)

        vm.toggleFlash()
        assertFalse(vm.isFlashOn.value)
        verify { cameraControl.enableTorch(false) }

        // Exception during bindToLifecycle is caught cleanly
        every { provider.bindToLifecycle(owner, any(), any(), any()) } throws IllegalStateException(
            "Camera busy"
        )
        vm.setupCamera(provider, owner, surfaceProvider)
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    @Test
    fun analyzeBarcodeProcessesFramesSkipsConcurrentAndClosesOnCleared() {
        val scanned = mutableListOf<List<String>>()
        val scanner = mockk<BarcodeScanner>(relaxed = true)
        val mockTask = mockk<Task<List<Barcode>>>(relaxed = true)
        val inputImage = mockk<InputImage>(relaxed = true)

        mockkStatic(BarcodeScanning::class)
        mockkStatic(InputImage::class)
        every { BarcodeScanning.getClient(any()) } returns scanner
        every { InputImage.fromMediaImage(any(), any()) } returns inputImage

        val successSlot = slot<OnSuccessListener<List<Barcode>>>()
        val failureSlot = slot<OnFailureListener>()
        val completeSlot = slot<OnCompleteListener<List<Barcode>>>()

        every { scanner.process(inputImage) } returns mockTask
        every {
            mockTask.addOnSuccessListener(
                any<Executor>(),
                capture(successSlot)
            )
        } returns mockTask
        every {
            mockTask.addOnFailureListener(
                any<Executor>(),
                capture(failureSlot)
            )
        } returns mockTask
        every {
            mockTask.addOnCompleteListener(
                any<Executor>(),
                capture(completeSlot)
            )
        } returns mockTask

        val vm = CameraScanViewModel(onBarcodesScanned = { scanned += it })

        // 1. Null mediaImage closes immediately
        val nullImageProxy = mockk<ImageProxy>(relaxed = true)
        every { nullImageProxy.image } returns null
        vm.analyzeBarcode(nullImageProxy)
        verify { nullImageProxy.close() }

        // 2. Valid mediaImage starts scan; concurrent frame while scanning is immediately closed
        val mediaImage = mockk<Image>(relaxed = true)
        val proxy1 = mockk<ImageProxy>(relaxed = true)
        every { proxy1.image } returns mediaImage
        every { proxy1.imageInfo.rotationDegrees } returns 90

        vm.analyzeBarcode(proxy1)

        val concurrentProxy = mockk<ImageProxy>(relaxed = true)
        vm.analyzeBarcode(concurrentProxy)
        verify { concurrentProxy.close() }

        // Deliver barcode success + failure + complete
        val barcodeWithVal = mockk<Barcode> { every { rawValue } returns "ESN-2026" }
        val barcodeNullVal = mockk<Barcode> { every { rawValue } returns null }
        successSlot.captured.onSuccess(listOf(barcodeWithVal, barcodeNullVal))
        assertEquals(listOf(listOf("ESN-2026")), scanned)

        // Empty list does not invoke callback
        successSlot.captured.onSuccess(listOf(barcodeNullVal))
        assertEquals(1, scanned.size)

        failureSlot.captured.onFailure(RuntimeException("MLKit error"))
        completeSlot.captured.onComplete(mockTask)
        verify { proxy1.close() }

        // Clear ViewModel via onCleared() -> closes initialized scanner and executor
        val onCleared = ViewModel::class.java.getDeclaredMethod("onCleared")
        onCleared.isAccessible = true
        onCleared.invoke(vm)
        verify { scanner.close() }
    }

    @Test
    fun emptyFormatsFallsBackToDefaultWithoutCrashing() {
        val vm = CameraScanViewModel(
            onBarcodesScanned = {},
            formats = emptySet(),
        )
        assertFalse(vm.isPermissionGranted.value)
        val onCleared = ViewModel::class.java.getDeclaredMethod("onCleared")
        onCleared.isAccessible = true
        onCleared.invoke(vm)
    }

    @Test
    fun cameraPermissionHandlerRendersInspectionModeGrantedAndDeniedStates() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)

        setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                CameraPermissionHandler(
                    onPermissionGranted = { BasicText("InspectGranted") },
                    onPermissionDenied = { BasicText("InspectDenied") },
                )
            }
            CameraPermissionHandler(
                onPermissionGranted = { BasicText("RealGranted") },
                onPermissionDenied = { BasicText("RealDenied") },
            )
        }

        onNodeWithText("InspectDenied").assertIsDisplayed()
        onNodeWithText("RealGranted").assertIsDisplayed()
    }

    @Test
    fun cameraPermissionHandlerRendersDeniedWhenPermissionNotGranted() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(Manifest.permission.CAMERA)

        setContent {
            CameraPermissionHandler(
                onPermissionGranted = { BasicText("Granted") },
                onPermissionDenied = { BasicText("Denied") },
            )
        }

        onNodeWithText("Denied").assertIsDisplayed()
    }

    @Test
    fun cameraScannerWiresPreviewViewToCameraProvider() = runComposeUiTest {
        val provider = mockk<ProcessCameraProvider>(relaxed = true)
        val camera = mockk<Camera>(relaxed = true)
        val cameraInfo = mockk<CameraInfo>(relaxed = true)
        every { camera.cameraInfo } returns cameraInfo
        every { cameraInfo.torchState } returns MutableLiveData(TorchState.OFF)
        every { cameraInfo.hasFlashUnit() } returns false
        every { provider.bindToLifecycle(any(), any(), any(), any()) } returns camera

        val immediateFuture = object : ListenableFuture<ProcessCameraProvider> {
            override fun addListener(listener: Runnable, executor: Executor) {
                executor.execute(listener)
            }

            override fun cancel(mayInterruptIfRunning: Boolean): Boolean = false
            override fun isCancelled(): Boolean = false
            override fun isDone(): Boolean = true
            override fun get(): ProcessCameraProvider = provider
            override fun get(
                timeout: Long,
                unit: java.util.concurrent.TimeUnit
            ): ProcessCameraProvider = provider
        }

        mockkObject(ProcessCameraProvider.Companion)
        every { ProcessCameraProvider.getInstance(any()) } returns immediateFuture

        val vm = CameraScanViewModel(onBarcodesScanned = {})
        setContent {
            CameraScanner(cameraScanViewModel = vm)
        }

        waitForIdle()
        verify { provider.unbindAll() }
    }
}
