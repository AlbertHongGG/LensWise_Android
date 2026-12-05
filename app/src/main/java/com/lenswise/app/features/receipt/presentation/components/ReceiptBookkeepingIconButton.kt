package com.lenswise.app.features.receipt.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lenswise.app.presentation.theme.AppColors

/**
 * 統一的極簡記帳狀態圖示按鈕 (Status-as-Action)。
 * - 未記帳：淺灰色
 * - 已記帳：翠綠色（點擊仍可再次匯入）
 * - 送出中：顯示細線進度圈並鎖定點擊
 */
@Composable
fun ReceiptBookkeepingIconButton(
    isExported: Boolean,
    isExporting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLightSurface: Boolean = false
) {
    val isDark = if (onLightSurface) false else isSystemInDarkTheme()

    val targetContainerColor = when {
        isExported -> AppColors.success.copy(alpha = 0.14f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val targetContentColor = when {
        isExported -> AppColors.success
        isDark -> Color.White.copy(alpha = 0.45f)
        else -> Color(0xFF94A3B8)
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = 220),
        label = "bookkeeping_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = tween(durationMillis = 220),
        label = "bookkeeping_tint"
    )

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                enabled = !isExporting,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isExporting) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription = if (isExported) "已記帳至 EquityTracker（點擊再次匯入）" else "記帳至 EquityTracker",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
