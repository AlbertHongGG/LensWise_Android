package com.lenswise.app.domain.model.currency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencySpecTest {

    @Test
    fun normalizeCode_trimsAndUppercases() {
        assertEquals("JPY", CurrencySpec.normalizeCode(" jpy "))
        assertEquals("TWD", CurrencySpec.normalizeCode("twd"))
        assertNull(CurrencySpec.normalizeCode("   "))
        assertNull(CurrencySpec.normalizeCode(null))
    }

    @Test
    fun resolveEquityTrackerSupported_returnsDefinitionForAll11SupportedCodes() {
        val supported = listOf("TWD", "JPY", "USD", "EUR", "KRW", "GBP", "HKD", "SGD", "AUD", "CNY", "THB")
        for (code in supported) {
            val def = CurrencySpec.resolveEquityTrackerSupported(code.lowercase())
            assertNotNull("Expected $code to be supported", def)
            assertEquals(code, def?.code)
        }
    }

    @Test
    fun resolveEquityTrackerSupported_returnsNullForUnsupportedOrUnknownCodes() {
        assertNull(CurrencySpec.resolveEquityTrackerSupported("VND"))
        assertNull(CurrencySpec.resolveEquityTrackerSupported("MYR"))
        assertNull(CurrencySpec.resolveEquityTrackerSupported("XYZ"))
        assertNull(CurrencySpec.resolveEquityTrackerSupported(null))
    }

    @Test
    fun displaySymbol_returnsSymbolForKnownAndCodeFallbackForUnknown() {
        assertEquals("NT$", CurrencySpec.displaySymbol("TWD"))
        assertEquals("¥", CurrencySpec.displaySymbol("JPY"))
        assertEquals("₫", CurrencySpec.displaySymbol("VND"))
        assertEquals("SEK", CurrencySpec.displaySymbol("sek"))
        assertNull(CurrencySpec.displaySymbol(""))
    }
}
