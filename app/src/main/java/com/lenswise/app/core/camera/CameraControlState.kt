package com.lenswise.app.core.camera

/**
 * 硬體對焦與測光真實執行狀態。
 */
enum class FocusStatus {
    FOCUSING,
    FOCUSED,
    FAILED
}

/**
 * 相機即時硬體控制狀態模型 (CameraControlState)。
 * 由 [CameraService] 透過 StateFlow 單向暴露給取景器 HUD。
 */
data class CameraControlState(
    val isReady: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 1.0f,
    val exposureIndex: Int = 0,
    val minExposureIndex: Int = 0,
    val maxExposureIndex: Int = 0,
    val exposureStepEv: Float = 0f,
    val isTorchAvailable: Boolean = false,
    val isTorchEnabled: Boolean = false
) {
    val isExposureSupported: Boolean
        get() = minExposureIndex < maxExposureIndex

    val exposureEvValue: Float
        get() = exposureIndex * exposureStepEv

    val exposureProgress: Float
        get() {
            val span = (maxExposureIndex - minExposureIndex).toFloat()
            if (span <= 0f) return 0.5f
            return ((exposureIndex - minExposureIndex) / span).coerceIn(0f, 1f)
        }
}
