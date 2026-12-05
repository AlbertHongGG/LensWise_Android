package com.lenswise.app.domain.model.location

import java.net.URLEncoder
import java.util.Locale

/**
 * 純 Kotlin Google Maps URI 建構器，負責生成標準 Geo URI 與網頁備援連結。
 */
object GoogleMapsUriBuilder {

    const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    fun buildGeoUriString(location: RecordLocation, label: String? = null): String {
        val latStr = formatCoord(location.latitude)
        val lngStr = formatCoord(location.longitude)
        val cleanLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        return if (cleanLabel != null) {
            val encodedLabel = URLEncoder.encode(cleanLabel, "UTF-8")
            "geo:$latStr,$lngStr?q=$latStr,$lngStr($encodedLabel)"
        } else {
            "geo:$latStr,$lngStr?q=$latStr,$lngStr"
        }
    }

    fun buildWebFallbackUrl(location: RecordLocation): String {
        val latStr = formatCoord(location.latitude)
        val lngStr = formatCoord(location.longitude)
        return "https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr"
    }

    private fun formatCoord(value: Double): String {
        return String.format(Locale.US, "%.6f", value)
    }
}
