package com.lenswise.app.features.scanner.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lenswise.app.core.camera.FocusStatus
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * 原生級對焦與伴隨式垂直 EV 亮度滑桿疊層 (FocusExposureOverlay)。
 *
 * 1. 真實反映 [FocusStatus]（對焦中白框呼吸、鎖定暖黃高亮、失敗短促轉淡紅）。
 * 2. 對焦框右側（近右邊緣時自動翻轉至左側）伴隨太陽圖示與細線軌道，呈現即時曝光補償進度。
 */
@Composable
fun FocusExposureOverlay(
    targetPoint: Offset?,
    focusStatus: FocusStatus,
    isExposureSupported: Boolean,
    exposureProgress: Float,
    isAdjustingEv: Boolean,
    interactionNonce: Long,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (targetPoint == null) return

    val density = LocalDensity.current
    val scaleAnim = remember { Animatable(1.3f) }
    val alphaAnim = remember { Animatable(1.0f) }

    LaunchedEffect(targetPoint) {
        scaleAnim.snapTo(1.3f)
        scaleAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(targetPoint, focusStatus, isAdjustingEv, interactionNonce) {
        alphaAnim.snapTo(1.0f)
        if (!isAdjustingEv && focusStatus != FocusStatus.FOCUSING) {
            delay(2600)
            alphaAnim.animateTo(
                targetValue = 0.0f,
                animationSpec = tween(durationMillis = 300)
            )
            onDismiss()
        }
    }

    val ringColor by animateColorAsState(
        targetValue = when (focusStatus) {
            FocusStatus.FOCUSING -> Color.White.copy(alpha = 0.92f)
            FocusStatus.FOCUSED -> Color(0xFFFFD54F)
            FocusStatus.FAILED -> Color(0xFFEF4444).copy(alpha = 0.85f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "focus_ring_color"
    )

    val boxSize = 66.dp
    val sliderGap = 12.dp
    val sliderWidth = 24.dp
    val sliderHeight = 112.dp
    val sunSize = 18.dp

    val boxSizePx = with(density) { boxSize.toPx() }
    val sliderGapPx = with(density) { sliderGap.toPx() }
    val sliderWidthPx = with(density) { sliderWidth.toPx() }
    val sliderHeightPx = with(density) { sliderHeight.toPx() }
    val sunSizePx = with(density) { sunSize.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .alpha(alphaAnim.value)
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        val ringLeftPx = (targetPoint.x - boxSizePx / 2f)
            .coerceIn(12f, (maxWidthPx - boxSizePx - 12f).coerceAtLeast(12f))
        val ringTopPx = (targetPoint.y - boxSizePx / 2f)
            .coerceIn(12f, (maxHeightPx - boxSizePx - 12f).coerceAtLeast(12f))

        // 對焦方框
        Box(
            modifier = Modifier
                .offset { IntOffset(ringLeftPx.roundToInt(), ringTopPx.roundToInt()) }
                .size(boxSize)
                .scale(scaleAnim.value)
                .border(
                    width = 1.6.dp,
                    color = ringColor,
                    shape = RoundedCornerShape(10.dp)
                )
        )

        // 伴隨式太陽 EV 亮度滑桿（自動判斷左右空間避免裁切）
        if (isExposureSupported) {
            val placeOnLeft = (ringLeftPx + boxSizePx + sliderGapPx + sliderWidthPx) > (maxWidthPx - 12f)
            val sliderLeftPx = if (placeOnLeft) {
                (ringLeftPx - sliderGapPx - sliderWidthPx).coerceAtLeast(8f)
            } else {
                ringLeftPx + boxSizePx + sliderGapPx
            }
            val sliderTopPx = (ringTopPx + boxSizePx / 2f - sliderHeightPx / 2f)
                .coerceIn(12f, (maxHeightPx - sliderHeightPx - 12f).coerceAtLeast(12f))

            val trackColor = ringColor.copy(alpha = if (isAdjustingEv) 0.85f else 0.45f)
            val usableTrackPx = (sliderHeightPx - sunSizePx).coerceAtLeast(1f)
            val sunOffsetY = ((1f - exposureProgress.coerceIn(0f, 1f)) * usableTrackPx).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(sliderLeftPx.roundToInt(), sliderTopPx.roundToInt()) }
                    .width(sliderWidth)
                    .height(sliderHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(sliderHeight)
                        .background(trackColor, RoundedCornerShape(1.dp))
                )
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "曝光亮度",
                    tint = ringColor,
                    modifier = Modifier
                        .offset { IntOffset(0, sunOffsetY) }
                        .size(sunSize)
                        .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                )
            }
        }
    }
}
