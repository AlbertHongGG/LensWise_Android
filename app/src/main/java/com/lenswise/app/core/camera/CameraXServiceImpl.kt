package com.lenswise.app.core.camera

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.MeteringPoint
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * 基於 AndroidX CameraX 1.4+ 的現代化相機服務實作。
 *
 * 核心能力：
 * 1. UseCaseGroup + ViewPort 幾何同步：確保預覽、點擊對焦座標與最終成片裁切一致。
 * 2. AF + AE + AWB 三合一對焦測光：回傳硬體真實對焦結果 [FocusStatus]。
 * 3. 原生級曝光補償 (EV)、真實倍率變焦 (ZoomRatio) 與常亮補光燈 (Torch) 控制。
 * 4. 低延遲快門 (CAPTURE_MODE_MINIMIZE_LATENCY) 減少手持拍攝模糊。
 */
class CameraXServiceImpl(
    private val appContext: Context
) : CameraService {

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var currentViewportAspectRatio: Float = 0f

    private val _controlState = MutableStateFlow(CameraControlState())
    override val controlState: StateFlow<CameraControlState> = _controlState.asStateFlow()

    private val mainExecutor by lazy { ContextCompat.getMainExecutor(appContext) }
    private val captureExecutor = Dispatchers.IO.asExecutor()

    private var activeTorchObserver: Observer<Int>? = null
    private var observedCamera: Camera? = null

    override suspend fun bindPreview(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        viewPort: ViewPort?,
        viewportAspectRatio: Float
    ): Result<Unit> = suspendCancellableCoroutine { continuation ->
        this.currentViewportAspectRatio = viewportAspectRatio
        val cameraProviderFuture = ProcessCameraProvider.getInstance(appContext)

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                this.cameraProvider = provider
                clearObservers()
                provider.unbindAll()

                val preview = Preview.Builder()
                    .build()
                    .also { it.setSurfaceProvider(surfaceProvider) }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                    .build()
                this.imageCapture = capture

                val useCaseGroup = UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(capture)
                    .apply {
                        if (viewPort != null) {
                            setViewPort(viewPort)
                        }
                    }
                    .build()

                val boundCamera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    useCaseGroup
                )
                this.camera = boundCamera
                syncHardwareCapabilities(boundCamera, lifecycleOwner)

                if (continuation.isActive) {
                    continuation.resume(Result.success(Unit))
                }
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }
        }, mainExecutor)
    }

    private fun syncHardwareCapabilities(boundCamera: Camera, lifecycleOwner: LifecycleOwner) {
        val info = boundCamera.cameraInfo
        val zoom = info.zoomState.value
        val exposure = info.exposureState
        val evRange = exposure.exposureCompensationRange
        val hasFlash = info.hasFlashUnit()

        _controlState.value = CameraControlState(
            isReady = true,
            zoomRatio = zoom?.zoomRatio ?: 1.0f,
            minZoomRatio = zoom?.minZoomRatio ?: 1.0f,
            maxZoomRatio = zoom?.maxZoomRatio ?: 1.0f,
            exposureIndex = exposure.exposureCompensationIndex,
            minExposureIndex = if (exposure.isExposureCompensationSupported) evRange.lower else 0,
            maxExposureIndex = if (exposure.isExposureCompensationSupported) evRange.upper else 0,
            exposureStepEv = exposure.exposureCompensationStep.toFloat(),
            isTorchAvailable = hasFlash,
            isTorchEnabled = info.torchState.value == TorchState.ON
        )

        if (hasFlash) {
            val observer = Observer<Int> { state ->
                _controlState.update { it.copy(isTorchEnabled = state == TorchState.ON) }
            }
            info.torchState.observe(lifecycleOwner, observer)
            observedCamera = boundCamera
            activeTorchObserver = observer
        }
    }

    private fun clearObservers() {
        val obs = activeTorchObserver
        val cam = observedCamera
        if (obs != null && cam != null) {
            cam.cameraInfo.torchState.removeObserver(obs)
        }
        activeTorchObserver = null
        observedCamera = null
    }

    override suspend fun capturePhoto(): Result<RawCameraCapture> = suspendCancellableCoroutine { continuation ->
        val capture = imageCapture
        if (capture == null) {
            continuation.resume(Result.failure(IllegalStateException("相機尚未就緒或未綁定生命週期")))
            return@suspendCancellableCoroutine
        }

        val capturedRatio = currentViewportAspectRatio

        capture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val buffer: ByteBuffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        if (continuation.isActive) {
                            continuation.resume(
                                Result.success(
                                    RawCameraCapture(
                                        jpegBytes = bytes,
                                        viewportAspectRatio = capturedRatio
                                    )
                                )
                            )
                        }
                    } catch (e: Exception) {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(e))
                        }
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(exception))
                    }
                }
            }
        )
    }

    override fun setZoomRatio(ratio: Float) {
        val state = _controlState.value
        val clamped = ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        _controlState.update { it.copy(zoomRatio = clamped) }
        camera?.cameraControl?.setZoomRatio(clamped)
    }

    override suspend fun focusAndMeter(meteringPoint: MeteringPoint): FocusStatus =
        suspendCancellableCoroutine { continuation ->
            val ctrl = camera?.cameraControl
            if (ctrl == null) {
                continuation.resume(FocusStatus.FAILED)
                return@suspendCancellableCoroutine
            }

            // 每次重新點擊對焦點時，將 EV 歸零以該點測光作為基準
            if (_controlState.value.isExposureSupported && _controlState.value.exposureIndex != 0) {
                ctrl.setExposureCompensationIndex(0)
                _controlState.update { it.copy(exposureIndex = 0) }
            }

            val action = FocusMeteringAction.Builder(
                meteringPoint,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
            )
                .setAutoCancelDuration(5000, TimeUnit.MILLISECONDS)
                .build()

            val future = ctrl.startFocusAndMetering(action)
            future.addListener({
                val status = try {
                    if (future.get().isFocusSuccessful) FocusStatus.FOCUSED else FocusStatus.FAILED
                } catch (_: Exception) {
                    FocusStatus.FAILED
                }
                if (continuation.isActive) {
                    continuation.resume(status)
                }
            }, mainExecutor)
        }

    override fun setExposureCompensationIndex(index: Int) {
        val state = _controlState.value
        if (!state.isExposureSupported) return
        val clamped = index.coerceIn(state.minExposureIndex, state.maxExposureIndex)
        _controlState.update { it.copy(exposureIndex = clamped) }
        camera?.cameraControl?.setExposureCompensationIndex(clamped)
    }

    override fun setTorchEnabled(enabled: Boolean) {
        val cam = camera ?: return
        if (!cam.cameraInfo.hasFlashUnit()) return
        cam.cameraControl.enableTorch(enabled)
        _controlState.update { it.copy(isTorchEnabled = enabled) }
    }

    override fun unbind() {
        mainExecutor.execute {
            runCatching {
                camera?.cameraControl?.enableTorch(false)
                clearObservers()
                cameraProvider?.unbindAll()
            }
            camera = null
            imageCapture = null
            _controlState.value = CameraControlState()
        }
    }

    override fun release() {
        unbind()
        cameraProvider = null
    }
}
