package com.lenswise.app.features.comparison.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * 沉浸式雙圖對照舞台 (ComparisonImmersiveStage)。
 *
 * 1:1 對齊 ProductDetailScreen 頂部 48% 滿版攝影視覺：
 * - 左右兩款商品各佔 50%，中央僅保留 2dp 極細接縫，徹底消除大隙縫與突兀佔位徽章。
 * - 頂部與底部交疊處鋪設微暗漸層，確保狀態列與右上角毛玻璃按鈕群的閱讀對比度。
 * - 超過兩款商品時支援點擊任意一側切換比較對手，並於交疊卡上方角落顯示低調切換提示。
 */
@Composable
fun ComparisonImmersiveStage(
    leftImageModel: Any?,
    rightImageModel: Any?,
    leftContentDescription: String,
    rightContentDescription: String,
    canSwitchContenders: Boolean,
    onStageClick: () -> Unit,
    cardOverlapHeight: Dp,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val seamColor = if (isDark) Color(0xFF121212) else Color.White.copy(alpha = 0.72f)

    Box(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            StageHalfPhoto(
                imageModel = leftImageModel,
                contentDescription = leftContentDescription,
                canSwitchContenders = canSwitchContenders,
                onClick = onStageClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(seamColor)
            )

            StageHalfPhoto(
                imageModel = rightImageModel,
                contentDescription = rightContentDescription,
                canSwitchContenders = canSwitchContenders,
                onClick = onStageClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // 頂部護目暗幕（確保狀態列與右上角毛玻璃按鈕群於亮色照片上依然清晰）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.36f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 底部交疊處微暗收邊
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.26f)
                        )
                    )
                )
        )

        // 多商品可切換提示（置於交疊卡上方外側角落，完全避開狀態列與右上角操作區）
        if (canSwitchContenders) {
            SwapAffordanceBadge(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = cardOverlapHeight + 12.dp)
            )

            SwapAffordanceBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = cardOverlapHeight + 12.dp)
            )
        }
    }
}

@Composable
private fun StageHalfPhoto(
    imageModel: Any?,
    contentDescription: String,
    canSwitchContenders: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    Box(
        modifier = modifier
            .background(if (isDark) Color(0xFF1E2130) else Color(0xFFE2E8F0))
            .then(
                if (canSwitchContenders) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SwapAffordanceBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = "切換比較商品",
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(16.dp)
        )
    }
}
