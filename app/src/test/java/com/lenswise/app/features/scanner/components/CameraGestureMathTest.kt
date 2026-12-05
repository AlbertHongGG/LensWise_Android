package com.lenswise.app.features.scanner.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraGestureMathTest {

    @Test
    fun calculatePinchZoomRatio_scalesMultiplicativelyAndClampsToHardwareBounds() {
        assertEquals(2.0f, CameraGestureMath.calculatePinchZoomRatio(1.0f, 2.0f, 0.6f, 8.0f), 0.001f)
        assertEquals(0.6f, CameraGestureMath.calculatePinchZoomRatio(1.0f, 0.3f, 0.6f, 8.0f), 0.001f)
        assertEquals(8.0f, CameraGestureMath.calculatePinchZoomRatio(5.0f, 2.0f, 0.6f, 8.0f), 0.001f)
    }

    @Test
    fun calculateExposureIndex_upwardDragBrightensAndDownwardDragDarkens() {
        // Range -12..12 (24 steps), dragRangePx = 240 -> 10px per step
        val brightened = CameraGestureMath.calculateExposureIndex(
            startIndex = 0,
            totalVerticalDragPx = -60f,
            dragRangePx = 240f,
            minIndex = -12,
            maxIndex = 12
        )
        assertEquals(6, brightened)

        val darkened = CameraGestureMath.calculateExposureIndex(
            startIndex = 4,
            totalVerticalDragPx = 100f,
            dragRangePx = 240f,
            minIndex = -12,
            maxIndex = 12
        )
        assertEquals(-6, darkened)

        val clamped = CameraGestureMath.calculateExposureIndex(
            startIndex = 10,
            totalVerticalDragPx = -200f,
            dragRangePx = 240f,
            minIndex = -12,
            maxIndex = 12
        )
        assertEquals(12, clamped)
    }

    @Test
    fun formatZoomRatio_formatsOneDecimalPlaceWithX() {
        assertEquals("0.6x", CameraGestureMath.formatZoomRatio(0.6f))
        assertEquals("1.0x", CameraGestureMath.formatZoomRatio(1.0f))
        assertEquals("2.4x", CameraGestureMath.formatZoomRatio(2.38f))
    }

    @Test
    fun isDefaultZoom_checksWithinTolerance() {
        assertTrue(CameraGestureMath.isDefaultZoom(1.0f))
        assertTrue(CameraGestureMath.isDefaultZoom(1.03f))
        assertFalse(CameraGestureMath.isDefaultZoom(1.2f))
        assertFalse(CameraGestureMath.isDefaultZoom(0.6f))
    }
}
