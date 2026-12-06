package com.lenswise.app.features.comparison.presentation.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.presentation.components.StreamingSkeleton
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 交疊主卡頂部之雙語品名對照標頭 (ComparisonContenderHeader)。
 *
 * 左右 50/50 空間精準對齊上方沉浸式攝影舞台，直接呈現兩款商品的翻譯主名稱與原文副標，
 * 不額外堆疊冗餘的比較主題標題或狀態標籤。
 */
@Composable
fun ComparisonContenderHeader(
    leftTranslatedName: String,
    leftOriginalName: String,
    rightTranslatedName: String,
    rightOriginalName: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth()) {
        ContenderTitleColumn(
            translatedName = leftTranslatedName,
            originalName = leftOriginalName,
            isStreaming = isStreaming,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )

        ContenderTitleColumn(
            translatedName = rightTranslatedName,
            originalName = rightOriginalName,
            isStreaming = isStreaming,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        )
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
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subColor = if (isDark) AppColors.textSecondaryDark else AppColors.textSecondaryLight

    Column(modifier = modifier) {
        if (translatedName.isBlank()) {
            if (isStreaming) {
                StreamingSkeleton(width = 120.dp, height = 18.dp, isDark = isDark)
                Spacer(modifier = Modifier.height(6.dp))
                StreamingSkeleton(width = 84.dp, height = 13.dp, isDark = isDark)
            }
        } else {
            Text(
                text = translatedName,
                fontFamily = OutfitFontFamily,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (originalName.isNotBlank() && originalName != translatedName) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = originalName,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
