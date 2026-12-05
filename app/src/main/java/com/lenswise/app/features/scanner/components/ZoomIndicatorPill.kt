package com.lenswise.app.features.scanner.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 動態手勢變焦倍率指示膠囊 (ZoomIndicatorPill)。
 * 僅在手勢縮放中或處於非 1.0x 倍率時浮現；輕點即可一鍵重置回 1.0x。
 */
@Composable
fun ZoomIndicatorPill(
    visible: Boolean,
    zoomRatio: Float,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val label = remember(zoomRatio) { CameraGestureMath.formatZoomRatio(zoomRatio) }
        val isDefault = remember(zoomRatio) { CameraGestureMath.isDefaultZoom(zoomRatio) }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.52f))
                .border(
                    width = 1.dp,
                    color = if (isDefault) Color.White.copy(alpha = 0.25f) else Color(0xFFFFD54F).copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onResetToDefault
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = OutfitFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDefault) Color.White else Color(0xFFFFD54F)
            )
        }
    }
}
