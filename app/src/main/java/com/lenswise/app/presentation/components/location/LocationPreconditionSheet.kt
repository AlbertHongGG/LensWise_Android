package com.lenswise.app.presentation.components.location

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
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
import com.lenswise.app.presentation.components.sheet.LensWiseFixedSheet
import com.lenswise.app.presentation.theme.AppColors
import com.lenswise.app.presentation.theme.OutfitFontFamily

enum class LocationSheetMode {
    GPS_DISABLED,
    PERMISSION_REQUIRED
}

/**
 * 精簡高對比的定位／GPS 前置守門底部面板 (LocationPreconditionSheet)。
 * 採用 LensWise 沉穩板岩色系與左右主次按鈕佈局，無冗長文案。
 */
@Composable
fun LocationPreconditionSheet(
    mode: LocationSheetMode,
    primaryActionText: String,
    secondaryActionText: String,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val sheetBg = if (isDark) AppColors.surfaceDark else Color.White
    val titleColor = if (isDark) Color.White else Color(0xFF1E293B)
    val subtitleColor = if (isDark) AppColors.textSecondaryDark else AppColors.textSecondaryLight

    val primaryBg = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val primaryText = if (isDark) Color(0xFF0F172A) else Color.White
    val secondaryBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    val isGpsOff = mode == LocationSheetMode.GPS_DISABLED
    val badgeColor = if (isGpsOff) AppColors.warning else AppColors.primary
    val icon = if (isGpsOff) Icons.Rounded.GpsOff else Icons.Rounded.LocationOn
    val title = if (isGpsOff) "未開啟 GPS" else "需定位權限"
    val subtitle = if (isGpsOff) "開啟以記錄拍攝地點" else "授權以記錄拍攝地點"

    LensWiseFixedSheet(
        onDismissRequest = onDismissRequest,
        isWrapContent = true,
        containerColor = sheetBg,
        headerContent = { dragModifier ->
            Box(
                modifier = dragModifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = OutfitFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        color = subtitleColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(secondaryBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = onSecondaryAction
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = secondaryActionText,
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(primaryBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = onPrimaryAction
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryActionText,
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText
                    )
                }
            }
        }
    }
}
