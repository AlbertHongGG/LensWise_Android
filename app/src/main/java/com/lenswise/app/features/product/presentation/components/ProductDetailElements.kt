package com.lenswise.app.features.product.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DryCleaning
import androidx.compose.material.icons.outlined.Iron
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.features.product.domain.ParsedSpecItem
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

/**
 * 抽屜強化標頭元件 (ProductSheetHeader)：
 * 品類圓角徽章 + 主標題 + 商品名稱副標，底部附帶單一極細分隔線作為滾動邊界。
 */
@Composable
fun ProductSheetHeader(
    icon: ImageVector,
    title: String,
    record: ProductLensRecord,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subtitleColor = if (isDark) AppColors.textSecondaryDark else AppColors.textSecondaryLight
    val badgeBg = if (isDark) Color.White.copy(alpha = 0.10f) else AppColors.primary.copy(alpha = 0.09f)
    val badgeTint = if (isDark) Color.White else AppColors.primary

    val productContext = buildString {
        if (record.brand.isNotBlank()) {
            append(record.brand)
            if (record.productName.isNotBlank()) append(" · ")
        }
        append(record.productName.ifBlank { record.category.displayName })
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = OutfitFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = productContext,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(
            thickness = 0.8.dp,
            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        )
    }
}

/**
 * 區塊標題語意圖示解析器 (SectionIconResolver)。
 */
object SectionIconResolver {
    fun resolve(sectionTitle: String): ImageVector {
        val text = sectionTitle.lowercase()
        return when {
            text.contains("材質") || text.contains("成分") || text.contains("配方") -> Icons.Outlined.Layers
            text.contains("版型") || text.contains("機能") || text.contains("款式") || text.contains("設計") -> Icons.Outlined.Style
            text.contains("洗滌") || text.contains("保養") || text.contains("清潔") -> Icons.Outlined.LocalLaundryService
            text.contains("用法") || text.contains("用量") || text.contains("使用") || text.contains("操作") -> Icons.Outlined.Schedule
            text.contains("適應") || text.contains("功效") || text.contains("特色") || text.contains("風味") -> Icons.Outlined.AutoAwesome
            text.contains("規格") || text.contains("尺寸") || text.contains("相容") || text.contains("範圍") -> Icons.Outlined.Tune
            text.contains("化學") || text.contains("營養") -> Icons.Outlined.Science
            else -> Icons.Outlined.BookmarkBorder
        }
    }
}

/**
 * 統一區塊標題元件 (ProductSectionTitle)。
 * 警語區與所有專業規格區塊共用此元件，以 17.sp Bold 與前置 18.dp 語意圖示建立明確視覺階層。
 */
@Composable
fun ProductSectionTitle(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val textColor = when {
        isWarning -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
        isDark -> Color.White
        else -> Color(0xFF0F172A)
    }
    val iconColor = when {
        isWarning -> textColor
        isDark -> Color(0xFF94A3B8)
        else -> AppColors.primary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

/**
 * 語意微圖示警語解析器 (CautionIconResolver)。
 */
object CautionIconResolver {
    fun resolve(caution: String): ImageVector {
        val text = caution.lowercase()
        return when {
            text.contains("熨燙") || text.contains("墊布") -> Icons.Outlined.Iron
            text.contains("乾洗") -> Icons.Outlined.DryCleaning
            text.contains("漂白") || text.contains("烘乾") || text.contains("手洗") || text.contains("機洗") || text.contains("水洗") ->
                Icons.Outlined.LocalLaundryService
            text.contains("駕駛") || text.contains("開車") || text.contains("機械") -> Icons.Outlined.DirectionsCar
            text.contains("孕") || text.contains("哺乳") -> Icons.Outlined.PregnantWoman
            text.contains("兒") || text.contains("歲") || text.contains("童") -> Icons.Outlined.ChildCare
            text.contains("酒精") || text.contains("酒") -> Icons.Outlined.LocalBar
            text.contains("過敏") || text.contains("素") || text.contains("麩") || text.contains("花生") || text.contains("乳") ->
                Icons.Outlined.NoFood
            text.contains("電壓") || text.contains("100v") || text.contains("110v") || text.contains("220v") || text.contains("電") ->
                Icons.Outlined.Bolt
            text.contains("高溫") || text.contains("火") || text.contains("燙") -> Icons.Outlined.Whatshot
            text.contains("防水") || text.contains("潮") || text.contains("水") -> Icons.Outlined.WaterDrop
            else -> Icons.Outlined.WarningAmber
        }
    }
}

/**
 * 語意微圖示警語膠囊列 (CautionBadgeFlow)：無生硬邊框，結合微圖示與柔和暖紅底色。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CautionBadgeFlow(
    cautions: List<String>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val badgeBg = if (isDark) Color(0xFFEF4444).copy(alpha = 0.16f) else Color(0xFFEF4444).copy(alpha = 0.09f)
    val badgeContent = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        cautions.forEach { caution ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = CautionIconResolver.resolve(caution),
                    contentDescription = null,
                    tint = badgeContent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = caution,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeContent
                )
            }
        }
    }
}

/**
 * 百分比視覺比例條元素 (CompositionBarItem)。
 * 將「表地：100% 尼龍」等比例資料渲染為具設計感的標籤 + 比例進度條。
 */
@Composable
fun CompositionBarItem(
    spec: ParsedSpecItem.PercentageSpec,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val textColor = if (isDark) Color.White else Color(0xFF1E293B)
    val labelBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)
    val labelColor = if (isDark) AppColors.textSecondaryDark else Color(0xFF475569)
    val trackBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val fillBrushColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    val fraction = (spec.percentage.coerceIn(0, 100)) / 100f

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!spec.label.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(labelBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = spec.label,
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = labelColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = spec.material,
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${spec.percentage}%",
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(fillBrushColor)
            )
        }
    }
}

/**
 * 無框鍵值屬性元素 (KeyValueAttributeItem)。
 */
@Composable
fun KeyValueAttributeItem(
    spec: ParsedSpecItem.KeyValueSpec,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val keyBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val keyColor = if (isDark) AppColors.textSecondaryDark else Color(0xFF475569)
    val valueColor = if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF1E293B)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(keyBg)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = spec.key,
                fontFamily = OutfitFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = keyColor
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = spec.value,
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 序號引導要點元素 (NumberedFeatureItem)。
 */
@Composable
fun NumberedFeatureItem(
    index: Int,
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val badgeBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val badgeColor = if (isDark) AppColors.textSecondaryDark else Color(0xFF475569)
    val bodyColor = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF334155)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                fontFamily = OutfitFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = text,
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = bodyColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 輕量化短詞彙標籤 (CompactIngredientChip)。
 */
@Composable
fun CompactIngredientChip(
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.045f)
    val textColor = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF334155)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            fontFamily = OutfitFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}
