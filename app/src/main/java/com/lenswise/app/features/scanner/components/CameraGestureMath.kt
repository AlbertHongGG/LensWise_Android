package com.lenswise.app.features.scanner.components

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 相機取景手勢純數學換算工具 (CameraGestureMath)。
 * 抽離 Compose 與 Android 平台依賴，確保 Pinch 變焦與 EV 亮度換算 100% 可在 JVM 精確測試。
 */
object CameraGestureMath {

    /**
     * 計算雙指捏合縮放後的新變焦倍率，嚴格夾限在裝置支援範圍內。
     */
    fun calculatePinchZoomRatio(
        currentRatio: Float,
        zoomFactor: Float,
        minRatio: Float,
        maxRatio: Float
    ): Float {
        if (maxRatio <= minRatio) return minRatio
        if (!zoomFactor.isFinite() || zoomFactor <= 0f) return currentRatio.coerceIn(minRatio, maxRatio)
        return (currentRatio * zoomFactor).coerceIn(minRatio, maxRatio)
    }

    /**
     * 計算手指垂直拖曳後的曝光補償索引 (EV Index)。
     * 向上拖曳 (verticalDragPx < 0) 為調亮 (Index 增加)，向下拖曳為調暗。
     */
    fun calculateExposureIndex(
        startIndex: Int,
        totalVerticalDragPx: Float,
        dragRangePx: Float,
        minIndex: Int,
        maxIndex: Int
    ): Int {
        if (maxIndex <= minIndex || dragRangePx <= 0f) return startIndex.coerceIn(minIndex, maxIndex)
        val totalSteps = (maxIndex - minIndex).toFloat()
        val deltaSteps = (-totalVerticalDragPx / dragRangePx) * totalSteps
        return (startIndex + deltaSteps.roundToInt()).coerceIn(minIndex, maxIndex)
    }

    /**
     * 格式化變焦倍率標籤（如 "0.6x"、"1.0x"、"2.3x"）。
     */
    fun formatZoomRatio(ratio: Float): String {
        val rounded = (ratio * 10f).roundToInt() / 10f
        return String.format(Locale.US, "%.1fx", rounded)
    }

    /**
     * 判斷目前倍率是否偏離預設 1.0x。
     */
    fun isDefaultZoom(ratio: Float): Boolean = abs(ratio - 1.0f) < 0.05f
}
