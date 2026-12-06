package com.lenswise.app.features.comparison.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.domain.model.comparison.ComparisonPoint
import com.lenswise.app.domain.model.comparison.ProductComparisonRecord
import com.lenswise.app.presentation.components.CapsulePageIndicator
import com.lenswise.app.presentation.components.StreamingSkeleton
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 純淨無框單維度比較輪播 (ComparisonDimensionPager)。
 *
 * 1. 直接融入交疊 32dp 主卡畫布，零框中框、零多餘頁碼標籤。
 * 2. 每次聚焦呈現單一比較維度：語意圖示 + 維度標題 + 無框左右雙欄內文（中央 0.8dp 垂直細線與上方品名中軸對齊）。
 * 3. 共用 [CapsulePageIndicator] 居中置於底部安全區上方。
 */
@Composable
fun ComparisonDimensionPager(
    record: ProductComparisonRecord,
    leftIndex: Int,
    rightIndex: Int,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val points = record.comparisonPoints

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (points.isEmpty()) {
            if (isStreaming) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    SkeletonDimensionContent(isDark = isDark)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            return
        }

        val pagerState = rememberPagerState(pageCount = { points.size })

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val point = points[page]
            DimensionPageContent(
                point = point,
                leftIndex = leftIndex,
                rightIndex = rightIndex,
                isDark = isDark
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        CapsulePageIndicator(
            pageCount = points.size,
            currentPage = pagerState.currentPage,
            activeColor = if (isDark) Color.White else Color(0xFF1E293B),
            inactiveColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun DimensionPageContent(
    point: ComparisonPoint,
    leftIndex: Int,
    rightIndex: Int,
    isDark: Boolean
) {
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val iconColor = if (isDark) AppColors.textSecondaryDark else AppColors.primary
    val bodyColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val leftVal = if (leftIndex in point.values.indices) point.values[leftIndex] else "-"
    val rightVal = if (rightIndex in point.values.indices) point.values[rightIndex] else "-"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        // 維度語意標題列
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = resolveAspectIcon(point.aspect),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = point.aspect,
                fontFamily = OutfitFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 無框左右雙欄內文（中央 0.8dp 細線與上方品名中軸對齊）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Text(
                text = leftVal,
                fontFamily = OutfitFontFamily,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = bodyColor,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp)
            )

            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .fillMaxHeight()
                    .background(dividerColor)
            )

            Text(
                text = rightVal,
                fontFamily = OutfitFontFamily,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = bodyColor,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SkeletonDimensionContent(isDark: Boolean) {
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    Column(modifier = Modifier.fillMaxWidth()) {
        StreamingSkeleton(width = 128.dp, height = 18.dp, isDark = isDark)
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp)
            ) {
                StreamingSkeleton(modifier = Modifier.fillMaxWidth(), height = 14.dp, isDark = isDark)
                Spacer(modifier = Modifier.height(10.dp))
                StreamingSkeleton(modifier = Modifier.fillMaxWidth(0.75f), height = 14.dp, isDark = isDark)
            }

            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .fillMaxHeight()
                    .background(dividerColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                StreamingSkeleton(modifier = Modifier.fillMaxWidth(), height = 14.dp, isDark = isDark)
                Spacer(modifier = Modifier.height(10.dp))
                StreamingSkeleton(modifier = Modifier.fillMaxWidth(0.75f), height = 14.dp, isDark = isDark)
            }
        }
    }
}

private fun resolveAspectIcon(aspect: String): ImageVector {
    val text = aspect.lowercase()
    return when {
        text.contains("顏色") || text.contains("包裝") || text.contains("外觀") -> Icons.Outlined.Palette
        text.contains("成分") || text.contains("配方") || text.contains("原料") -> Icons.Outlined.Science
        text.contains("材質") || text.contains("質地") || text.contains("布料") -> Icons.Outlined.Layers
        text.contains("風味") || text.contains("口感") || text.contains("料理") || text.contains("味道") ->
            Icons.Outlined.Restaurant
        text.contains("款式") || text.contains("版型") || text.contains("設計") -> Icons.Outlined.Style
        text.contains("品牌") || text.contains("產地") -> Icons.Outlined.BookmarkBorder
        text.contains("規格") || text.contains("尺寸") || text.contains("容量") || text.contains("重量") ->
            Icons.Outlined.Tune
        else -> Icons.Outlined.AutoAwesome
    }
}
