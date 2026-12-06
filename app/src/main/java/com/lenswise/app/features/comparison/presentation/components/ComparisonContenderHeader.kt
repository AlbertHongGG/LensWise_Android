package com.lenswise.app.features.comparison.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.presentation.components.StreamingSkeleton
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 交疊主卡頂部之主題與雙語品名對照標頭 (ComparisonContenderHeader)。
 *
 * 1:1 對齊 HeroTitleOverlay 視覺層級：
 * 1. 獨立頂部情境膠囊列（「商品比對 · N 款」），不擠壓下方標題空間。
 * 2. 全寬 24sp ExtraBold 主題大標題，確立唯一視覺主錨點。
 * 3. 降階 14sp 柔和雙語品名列，中央以 0.8dp 淺色垂直細線貫穿對齊上下視覺中軸。
 */
@Composable
fun ComparisonContenderHeader(
    title: String,
    totalProductCount: Int,
    leftTranslatedName: String,
    leftOriginalName: String,
    rightTranslatedName: String,
    rightOriginalName: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val titleColor = if (isDark) Color.White else Color(0xFF111418)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val badgeLabel = if (totalProductCount > 2) {
        "商品比對 · $totalProductCount 款"
    } else {
        "商品比對"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. 獨立頂部情境膠囊列
        if (title.isBlank() && isStreaming) {
            StreamingSkeleton(
                width = 112.dp,
                height = 24.dp,
                shape = RoundedCornerShape(20.dp),
                isDark = isDark
            )
            Spacer(modifier = Modifier.height(12.dp))
            StreamingSkeleton(width = 230.dp, height = 26.dp, isDark = isDark)
        } else {
            Text(
                text = badgeLabel,
                fontFamily = OutfitFontFamily,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = AppColors.primary.copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppColors.primary.copy(alpha = 0.95f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 全寬主題大標題（絕對主視覺）
            Text(
                text = title.ifBlank { "商品比對分析" },
                fontFamily = OutfitFontFamily,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. 降階雙語品名列 + 中央 0.8dp 垂直細線（對齊上下視覺中軸）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            ContenderTitleColumn(
                translatedName = leftTranslatedName,
                originalName = leftOriginalName,
                isStreaming = isStreaming,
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

            ContenderTitleColumn(
                translatedName = rightTranslatedName,
                originalName = rightOriginalName,
                isStreaming = isStreaming,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            )
        }
    }
}

@Composable
private fun ContenderTitleColumn(
    translatedName: String,
    originalName: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val nameColor = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF334155)
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Column(modifier = modifier) {
        if (translatedName.isBlank()) {
            if (isStreaming) {
                StreamingSkeleton(width = 110.dp, height = 15.dp, isDark = isDark)
                Spacer(modifier = Modifier.height(6.dp))
                StreamingSkeleton(width = 76.dp, height = 12.dp, isDark = isDark)
            }
        } else {
            Text(
                text = translatedName,
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = nameColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (originalName.isNotBlank() && originalName != translatedName) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = originalName,
                    fontFamily = OutfitFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
