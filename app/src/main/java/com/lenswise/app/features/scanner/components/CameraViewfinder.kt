package com.lenswise.app.features.scanner.components

import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lenswise.app.core.camera.CameraService
import com.lenswise.app.core.camera.FocusStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 全螢幕相機視口元件 (CameraViewfinder)。
 *
 * 1. 使用單一 `awaitEachGesture` 統一手勢狀態機，徹底消除對焦與縮放手勢衝突：
 *    - 雙指捏合：真實倍率連續變焦 (Pinch-to-Zoom)
 *    - 對焦後單指上下滑動：即時調整曝光亮度 (EV)
 *    - 單指輕點：執行 AF + AE + AWB 三合一對焦測光
 * 2. 等待 PreviewView 佈局完成後再綁定 `viewPort`，確保所見即所得。
 */
@Composable
fun CameraViewfinder(
    cameraService: CameraService,
    isActive: Boolean = true,
    onZoomGestureActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val controlState by cameraService.controlState.collectAsState()
    val latestControlState by rememberUpdatedState(controlState)
    val latestOnZoomActive by rememberUpdatedState(onZoomGestureActiveChanged)

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var focusTarget by remember { mutableStateOf<Offset?>(null) }
    var focusStatus by remember { mutableStateOf(FocusStatus.FOCUSING) }
    var isAdjustingEv by remember { mutableStateOf(false) }
    var focusInteractionNonce by remember { mutableLongStateOf(0L) }
    var activeFocusJob by remember { mutableStateOf<Job?>(null) }
    var gestureNonce by remember { mutableIntStateOf(0) }

    val evDragRangePx = with(density) { 180.dp.toPx() }

    LaunchedEffect(lifecycleOwner, previewView, isActive, previewSize) {
        if (isActive && previewSize.width > 0 && previewSize.height > 0) {
            val ratio = previewSize.width.toFloat() / previewSize.height.toFloat()
            cameraService.bindPreview(
                lifecycleOwner = lifecycleOwner,
                surfaceProvider = previewView.surfaceProvider,
                viewPort = previewView.viewPort,
                viewportAspectRatio = ratio
            )
        } else if (!isActive) {
            focusTarget = null
            cameraService.unbind()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeFocusJob?.cancel()
            cameraService.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { previewSize = it }
            .pointerInput(gestureNonce) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downPosition = firstDown.position
                    val touchSlop = viewConfiguration.touchSlop

                    var isPinching = false
                    var isEvDragging = false
                    var totalVerticalDrag = 0f
                    var lastPosition = downPosition
                    val startEvIndex = latestControlState.exposureIndex
                    var workingZoomRatio = latestControlState.zoomRatio

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.filter { it.pressed }

                        if (pressedPointers.isEmpty()) {
                            break
                        }

                        if (pressedPointers.size >= 2) {
                            if (!isPinching) {
                                isPinching = true
                                isEvDragging = false
                                isAdjustingEv = false
                                workingZoomRatio = latestControlState.zoomRatio
                                latestOnZoomActive(true)
                            }
                            val zoomFactor = event.calculateZoom()
                            if (zoomFactor != 1f) {
                                val state = latestControlState
                                workingZoomRatio = CameraGestureMath.calculatePinchZoomRatio(
                                    currentRatio = workingZoomRatio,
                                    zoomFactor = zoomFactor,
                                    minRatio = state.minZoomRatio,
                                    maxRatio = state.maxZoomRatio
                                )
                                cameraService.setZoomRatio(workingZoomRatio)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!isPinching) {
                            val change = pressedPointers.first()
                            val deltaY = change.position.y - lastPosition.y
                            lastPosition = change.position

                            val state = latestControlState
                            val canAdjustEv = focusTarget != null && state.isExposureSupported

                            if (!isEvDragging && canAdjustEv) {
                                val distFromDown = (change.position - downPosition).getDistance()
                                if (distFromDown > touchSlop &&
                                    abs(change.position.y - downPosition.y) > abs(change.position.x - downPosition.x)
                                ) {
                                    isEvDragging = true
                                    isAdjustingEv = true
                                    totalVerticalDrag = change.position.y - downPosition.y
                                }
                            } else if (isEvDragging) {
                                totalVerticalDrag += deltaY
                            }

                            if (isEvDragging) {
                                val newIndex = CameraGestureMath.calculateExposureIndex(
                                    startIndex = startEvIndex,
                                    totalVerticalDragPx = totalVerticalDrag,
                                    dragRangePx = evDragRangePx,
                                    minIndex = state.minExposureIndex,
                                    maxIndex = state.maxExposureIndex
                                )
                                cameraService.setExposureCompensationIndex(newIndex)
                                focusInteractionNonce++
                                change.consume()
                            }
                        }
                    }

                    if (isPinching) {
                        latestOnZoomActive(false)
                    } else if (isEvDragging) {
                        isAdjustingEv = false
                        focusInteractionNonce++
                    } else {
                        // 單指輕點：AF + AE + AWB 對焦測光
                        focusTarget = downPosition
                        focusStatus = FocusStatus.FOCUSING
                        focusInteractionNonce++

                        activeFocusJob?.cancel()
                        activeFocusJob = scope.launch {
                            val point = previewView.meteringPointFactory.createPoint(
                                downPosition.x,
                                downPosition.y
                            )
                            val result = cameraService.focusAndMeter(point)
                            focusStatus = result
                            focusInteractionNonce++
                        }
                    }
                }
            }
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        FocusExposureOverlay(
            targetPoint = focusTarget,
            focusStatus = focusStatus,
            isExposureSupported = controlState.isExposureSupported,
            exposureProgress = controlState.exposureProgress,
            isAdjustingEv = isAdjustingEv,
            interactionNonce = focusInteractionNonce,
            onDismiss = {
                focusTarget = null
                isAdjustingEv = false
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
