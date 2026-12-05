package com.lenswise.app.features.product.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import com.lenswise.app.domain.model.product.ProductCategory
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.presentation.components.GlassActionButton
import com.lenswise.app.presentation.components.sheet.LensWiseAdjustableDrawer
import com.lenswise.app.presentation.components.sheet.LensWiseSheetHandle
import com.lenswise.app.presentation.theme.AppColors

/**
 * 商品右上方浮動操作互動面板 (InteractiveDetailPanel)。
 * 1:1 對齊 LensWise Flutter 版與圖一：
 * 水平並排 3 顆極致毛玻璃按鈕（成分與過敏原、適合對象分析、AI 深度對話）。
 * 支援串流即時響應（直接讀取屬性，絕不靜態快取）與 Haze 即時高斯模糊。
 */
@Composable
fun InteractiveDetailPanel(
    record: ProductLensRecord,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    var showDetailsSheet by remember { mutableStateOf(false) }
    var showProsConsSheet by remember { mutableStateOf(false) }

    val hasDetails = record.detailSections.isNotEmpty() || record.cautions.isNotEmpty()
    val hasProsCons = record.whenRecommended.isNotEmpty() || record.whenNotRecommended.isNotEmpty()
    val detailIcon = record.category.resolveIcon()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasDetails) {
            GlassActionButton(
                icon = detailIcon,
                contentDescription = record.category.detailSheetTitle,
                onClick = { showDetailsSheet = true },
                hazeState = hazeState
            )
        }

        if (hasProsCons) {
            GlassActionButton(
                icon = Icons.Outlined.PeopleOutline,
                contentDescription = "適合對象分析",
                onClick = { showProsConsSheet = true },
                hazeState = hazeState
            )
        }

        GlassActionButton(
            icon = Icons.Default.AutoAwesome,
            contentDescription = "AI 深度探討",
            onClick = onOpenChat,
            hazeState = hazeState
        )
    }

    if (showDetailsSheet) {
        val isDark = isSystemInDarkTheme()
        LensWiseAdjustableDrawer(
            onDismissRequest = { showDetailsSheet = false },
            defaultHeightRatio = 0.65f,
            maxHeightRatio = 0.90f,
            hasScrim = true,
            headerContent = { dragModifier ->
                Column(
                    modifier = dragModifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    LensWiseSheetHandle(isDark = isDark)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        Icon(
                            imageVector = detailIcon,
                            contentDescription = null,
                            tint = AppColors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = record.category.detailSheetTitle,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF111418),
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            },
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp)
                ) {
                    ProductDetailsSheetBody(record = record)
                }
            }
        )
    }

    if (showProsConsSheet) {
        val isDark = isSystemInDarkTheme()
        LensWiseAdjustableDrawer(
            onDismissRequest = { showProsConsSheet = false },
            defaultHeightRatio = 0.65f,
            maxHeightRatio = 0.90f,
            hasScrim = true,
            headerContent = { dragModifier ->
                Column(
                    modifier = dragModifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    LensWiseSheetHandle(isDark = isDark)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PeopleOutline,
                            contentDescription = null,
                            tint = AppColors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "適合對象分析",
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF111418),
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            },
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp)
                ) {
                    ProsConsSheetBody(record = record)
                }
            }
        )
    }
}

private fun ProductCategory.resolveIcon(): ImageVector = when (this) {
    ProductCategory.FOOD -> Icons.Outlined.Restaurant
    ProductCategory.MEDICINE -> Icons.Outlined.Medication
    ProductCategory.COSMETIC -> Icons.Outlined.Spa
    ProductCategory.APPAREL -> Icons.Outlined.Checkroom
    ProductCategory.ELECTRONICS_TOOL -> Icons.Outlined.Build
    ProductCategory.HOUSEHOLD -> Icons.Outlined.Home
    ProductCategory.GENERAL -> Icons.Outlined.Info
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetailsSheetBody(record: ProductLensRecord) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val titleColor = if (isDark) Color.White else Color(0xFF111418)
    val bodyColor = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF334155)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        if (record.cautions.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = record.category.cautionSectionTitle,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444)
                    )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val useChipsForCautions = record.cautions.all { it.length <= 14 }
            if (useChipsForCautions) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    record.cautions.forEach { caution ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFFEF4444).copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = caution,
                                color = Color(0xFFEF4444),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                record.cautions.forEach { caution ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 10.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                        Text(
                            text = caution,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        if (record.detailSections.isEmpty()) {
            Text(
                text = "無額外規格明細",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    color = Color.Gray
                )
            )
        } else {
            record.detailSections.forEachIndexed { index, section ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(20.dp))
                }
                Text(
                    text = section.title,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))

                val useTagFlow = section.items.size > 1 && section.items.all { it.length <= 16 }
                if (useTagFlow) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        section.items.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                        else Color.Black.copy(alpha = 0.05f)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = item,
                                    fontSize = 13.sp,
                                    color = bodyColor
                                )
                            }
                        }
                    }
                } else {
                    section.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp, end = 10.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.secondary)
                            )
                            Text(
                                text = item,
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = bodyColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProsConsSheetBody(record: ProductLensRecord) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        ProsConsBlock(
            title = "推薦情境",
            icon = Icons.Outlined.CheckCircle,
            color = Color(0xFF10B981),
            items = record.whenRecommended
        )

        Spacer(modifier = Modifier.height(24.dp))

        ProsConsBlock(
            title = "不推薦情境",
            icon = Icons.Outlined.Cancel,
            color = Color(0xFFEF4444),
            items = record.whenNotRecommended
        )
    }
}

@Composable
private fun ProsConsBlock(
    title: String,
    icon: ImageVector,
    color: Color,
    items: List<String>
) {
    val isDark = isSystemInDarkTheme()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Text(
                text = "無特別註明",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    color = Color.Gray
                )
            )
        } else {
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, end = 10.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(
                        text = item,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = if (isDark) Color.White.copy(alpha = 0.9f) else Color(0xFF2D3748)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
