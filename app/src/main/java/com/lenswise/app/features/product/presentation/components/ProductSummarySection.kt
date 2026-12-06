package com.lenswise.app.features.product.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.presentation.components.StreamingSkeleton
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 無框一體化商品摘要區塊 (ProductSummarySection)。
 * 直接融入外層白色大底卡：極細過渡分隔線 + 高可讀性摘要正文 + 可點擊重點速覽膠囊。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductSummarySection(
    record: ProductLensRecord,
    isLiveSession: Boolean,
    onOpenSheet: (ProductDetailSheetType) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val summary = record.summary

    if (summary.isBlank()) {
        if (!isLiveSession) return
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
            )
            Spacer(modifier = Modifier.height(20.dp))
            StreamingSkeleton(
                modifier = Modifier.fillMaxWidth(),
                height = 14.dp,
                isDark = isDark
            )
            Spacer(modifier = Modifier.height(10.dp))
            StreamingSkeleton(
                modifier = Modifier.fillMaxWidth(0.92f),
                height = 14.dp,
                isDark = isDark
            )
            Spacer(modifier = Modifier.height(10.dp))
            StreamingSkeleton(
                width = 180.dp,
                height = 14.dp,
                isDark = isDark
            )
        }
        return
    }

    val bodyColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    val hasCautions = record.cautions.isNotEmpty()
    val hasDetails = record.detailSections.isNotEmpty()
    val hasProsCons = record.whenRecommended.isNotEmpty() || record.whenNotRecommended.isNotEmpty()

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 0.8.dp,
            color = dividerColor
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = summary,
            fontFamily = OutfitFontFamily,
            fontSize = 15.5.sp,
            lineHeight = 25.sp,
            color = bodyColor
        )

        if (hasCautions || hasDetails || hasProsCons) {
            Spacer(modifier = Modifier.height(20.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasCautions) {
                    SummaryAnchorPill(
                        icon = Icons.Outlined.WarningAmber,
                        text = "${record.cautions.size} 項注意事項",
                        isWarning = true,
                        onClick = { onOpenSheet(ProductDetailSheetType.DETAILS) }
                    )
                }

                if (hasDetails) {
                    SummaryAnchorPill(
                        icon = record.category.resolveIcon(),
                        text = record.category.detailSheetTitle,
                        isWarning = false,
                        onClick = { onOpenSheet(ProductDetailSheetType.DETAILS) }
                    )
                }

                if (hasProsCons) {
                    SummaryAnchorPill(
                        icon = Icons.Outlined.PeopleOutline,
                        text = "適合對象",
                        isWarning = false,
                        onClick = { onOpenSheet(ProductDetailSheetType.PROS_CONS) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryAnchorPill(
    icon: ImageVector,
    text: String,
    isWarning: Boolean,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = when {
        isWarning && isDark -> Color(0xFFEF4444).copy(alpha = 0.16f)
        isWarning -> Color(0xFFEF4444).copy(alpha = 0.08f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.045f)
    }
    val contentColor = when {
        isWarning && isDark -> Color(0xFFFCA5A5)
        isWarning -> Color(0xFFDC2626)
        isDark -> AppColors.textSecondaryDark
        else -> Color(0xFF475569)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            fontFamily = OutfitFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )
    }
}
