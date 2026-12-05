package com.lenswise.app.presentation.components.location

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * 精緻極簡的定位／GPS 前置守門底部面板 (LocationPreconditionSheet)。
 * 復用 [LensWiseFixedSheet] 統一視覺規範，僅呈現關鍵重點與明確操作。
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
    val titleColor = if (isDark) Color.White else AppColors.textPrimaryLight
    val subtitleColor = if (isDark) AppColors.textSecondaryDark else AppColors.textSecondaryLight

    val isGpsOff = mode == LocationSheetMode.GPS_DISABLED
    val accentColor = if (isGpsOff) AppColors.warning else AppColors.electricBlue
    val icon = if (isGpsOff) Icons.Rounded.GpsOff else Icons.Rounded.LocationOn
    val title = if (isGpsOff) "尚未開啟 GPS 定位" else "需要定位權限"
    val subtitle = if (isGpsOff) {
        "開啟後可為本次掃描紀錄標記拍攝地點"
    } else {
        "授權後即可於掃描紀錄中保存拍攝地點"
    }

    LensWiseFixedSheet(
        onDismissRequest = onDismissRequest,
        isWrapContent = true,
        containerColor = sheetBg,
        headerContent = { dragModifier ->
            Box(
                modifier = dragModifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.14f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                color = subtitleColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.electricBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = primaryActionText,
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onSecondaryAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = secondaryActionText,
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor
                )
            }
        }
    }
}
