package com.lenswise.app.domain.model.location

import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleMapsUriBuilderTest {

    @Test
    fun buildGeoUriString_withLabel_encodesCoordinatesAndLabel() {
        val loc = RecordLocation(latitude = 35.170915, longitude = 136.881537)
        val uri = GoogleMapsUriBuilder.buildGeoUriString(loc, "名古屋站")
        assertEquals(
            "geo:35.170915,136.881537?q=35.170915,136.881537(%E5%90%8D%E5%8F%A4%E5%B1%8B%E7%AB%99)",
            uri
        )
    }

    @Test
    fun buildGeoUriString_withoutLabel_omitsParentheses() {
        val loc = RecordLocation(latitude = 25.033964, longitude = 121.564468)
        assertEquals("geo:25.033964,121.564468?q=25.033964,121.564468", GoogleMapsUriBuilder.buildGeoUriString(loc, "  "))
    }

    @Test
    fun buildWebFallbackUrl_formatsGoogleMapsSearchUrl() {
        val loc = RecordLocation(latitude = 25.033964, longitude = 121.564468)
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=25.033964,121.564468",
            GoogleMapsUriBuilder.buildWebFallbackUrl(loc)
        )
    }
}
