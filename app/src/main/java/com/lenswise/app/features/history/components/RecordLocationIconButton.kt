package com.lenswise.app.features.history.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lenswise.app.domain.model.location.GoogleMapsUriBuilder
import com.lenswise.app.domain.model.location.RecordLocation
import com.lenswise.app.presentation.notification.NotificationController

/**
 * 統一的極簡無背景地點圖示按鈕 (RecordLocationIconButton)。
 * 與收據分享按鈕採用完全一致的尺寸與無底色視覺語言，點擊直接跳轉 Google Maps。
 */
@Composable
fun RecordLocationIconButton(
    location: RecordLocation,
    label: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val tint = if (isDark) Color.White.copy(alpha = 0.45f) else Color(0xFF94A3B8)

    Box(
        modifier = modifier
            .size(28.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 16.dp),
                onClick = { openInGoogleMaps(context, location, label) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.LocationOn,
            contentDescription = "於 Google Maps 查看地點",
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun openInGoogleMaps(
    context: Context,
    location: RecordLocation,
    label: String?
) {
    val geoUri = Uri.parse(GoogleMapsUriBuilder.buildGeoUriString(location, label))
    val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage(GoogleMapsUriBuilder.GOOGLE_MAPS_PACKAGE)
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: ActivityNotFoundException) {
        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            context.startActivity(genericGeoIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(GoogleMapsUriBuilder.buildWebFallbackUrl(location))
            )
            runCatching { context.startActivity(webIntent) }
                .onFailure { NotificationController.showError("無法開啟地圖應用程式") }
        }
    }
}
