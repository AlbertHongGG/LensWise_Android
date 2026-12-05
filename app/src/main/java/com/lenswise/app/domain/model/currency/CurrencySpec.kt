package com.lenswise.app.domain.model.currency

import java.util.Locale

data class CurrencyDefinition(
    val code: String,
    val symbol: String,
    val minorUnitDigits: Int,
    val isSupportedByEquityTracker: Boolean
)

/**
 * 全應用程式統一的 ISO 4217 幣別規格與顯示符號定義 (Single Source of Truth)。
 * 符號與小數位數對齊 EquityTracker `CurrencySpec`。
 */
object CurrencySpec {

    private val definitions: Map<String, CurrencyDefinition> = listOf(
        // EquityTracker 原生支援的 11 種幣別
        CurrencyDefinition("TWD", "NT$", 0, isSupportedByEquityTracker = true),
        CurrencyDefinition("JPY", "¥", 0, isSupportedByEquityTracker = true),
        CurrencyDefinition("USD", "US$", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("EUR", "€", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("KRW", "₩", 0, isSupportedByEquityTracker = true),
        CurrencyDefinition("GBP", "£", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("HKD", "HK$", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("SGD", "S$", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("AUD", "A$", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("CNY", "CN¥", 2, isSupportedByEquityTracker = true),
        CurrencyDefinition("THB", "฿", 2, isSupportedByEquityTracker = true),
        // 常見擴充顯示幣別（EquityTracker 尚未支援）
        CurrencyDefinition("VND", "₫", 0, isSupportedByEquityTracker = false),
        CurrencyDefinition("MYR", "RM", 2, isSupportedByEquityTracker = false),
        CurrencyDefinition("CAD", "CA$", 2, isSupportedByEquityTracker = false),
        CurrencyDefinition("CHF", "CHF", 2, isSupportedByEquityTracker = false),
        CurrencyDefinition("NZD", "NZ$", 2, isSupportedByEquityTracker = false),
        CurrencyDefinition("PHP", "₱", 2, isSupportedByEquityTracker = false),
        CurrencyDefinition("IDR", "Rp", 0, isSupportedByEquityTracker = false)
    ).associateBy { it.code }

    fun normalizeCode(rawCode: String?): String? {
        return rawCode?.trim()?.uppercase(Locale.US)?.ifEmpty { null }
    }

    fun resolve(rawCode: String?): CurrencyDefinition? {
        val code = normalizeCode(rawCode) ?: return null
        return definitions[code]
    }

    fun resolveEquityTrackerSupported(rawCode: String?): CurrencyDefinition? {
        return resolve(rawCode)?.takeIf { it.isSupportedByEquityTracker }
    }

    fun displaySymbol(rawCode: String?): String? {
        val code = normalizeCode(rawCode) ?: return null
        return definitions[code]?.symbol ?: code
    }
}
