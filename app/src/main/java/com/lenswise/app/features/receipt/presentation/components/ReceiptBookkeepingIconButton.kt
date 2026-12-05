package com.lenswise.app.features.receipt.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lenswise.app.presentation.theme.AppColors

/**
 * 統一的極簡無背景分享記帳圖示按鈕 (Status-as-Action)。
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

    val targetContentColor = when {
        isExported -> AppColors.success
        isDark -> Color.White.copy(alpha = 0.45f)
        else -> Color(0xFF94A3B8)
    }

    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = tween(durationMillis = 220),
        label = "bookkeeping_tint"
    )

    Box(
        modifier = modifier
            .size(28.dp)
            .clickable(
                enabled = !isExporting,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 16.dp),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isExporting) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.8.dp,
                color = contentColor
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = if (isExported) "已記帳至 EquityTracker（點擊再次匯入）" else "分享記帳至 EquityTracker",
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
