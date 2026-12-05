package com.lenswise.app.features.product.domain

/**
 * 規格條目語意解析結果 (ParsedSpecItem)。
 */
sealed interface ParsedSpecItem {
    /** 含百分比的成分／比例條目（如「表地：100% 尼龍」、「棉 65%」） */
    data class PercentageSpec(
        val label: String?,
        val material: String,
        val percentage: Int
    ) : ParsedSpecItem

    /** 鍵值對屬性條目（如「款式：女裝立領防風外套」、「電壓：100V」） */
    data class KeyValueSpec(
        val key: String,
        val value: String
    ) : ParsedSpecItem

    /** 純文字說明或短詞彙 */
    data class TextSpec(
        val text: String
    ) : ParsedSpecItem
}

/**
 * 純 Kotlin 商品規格條目語意解析器 (SpecItemParser)。
 * 將非結構化字串自動分類為比例條、鍵值對或純文字，驅動對應 UI 元素渲染。
 */
object SpecItemParser {

    private val PERCENT_REGEX = Regex("""(\d{1,3})\s*%""")
    private val COLON_SPLIT_REGEX = Regex("""[：:]""")

    fun parse(raw: String): ParsedSpecItem {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedSpecItem.TextSpec("")

        val colonIndex = findKeyValueColonIndex(trimmed)
        val keyPart = if (colonIndex > 0) trimmed.substring(0, colonIndex).trim() else null
        val valuePart = if (colonIndex > 0) trimmed.substring(colonIndex + 1).trim() else trimmed

        // 1. 優先偵測含百分比之成分／比例條目（僅限簡短條目且百分比為 1..100）
        val percentMatch = PERCENT_REGEX.find(valuePart)
        if (percentMatch != null && valuePart.length <= 32) {
            val pct = percentMatch.groupValues[1].toIntOrNull()
            if (pct != null && pct in 1..100) {
                val material = valuePart.removeRange(percentMatch.range).trim()
                if (material.isNotEmpty()) {
                    return ParsedSpecItem.PercentageSpec(
                        label = keyPart,
                        material = material,
                        percentage = pct
                    )
                }
            }
        }

        // 2. 偵測一般鍵值對（鍵名精簡 <= 12 字元）
        if (!keyPart.isNullOrEmpty() && valuePart.isNotEmpty()) {
            return ParsedSpecItem.KeyValueSpec(key = keyPart, value = valuePart)
        }

        // 3. 純文字說明或短詞彙
        return ParsedSpecItem.TextSpec(trimmed)
    }

    private fun findKeyValueColonIndex(text: String): Int {
        val match = COLON_SPLIT_REGEX.find(text) ?: return -1
        val idx = match.range.first
        if (idx <= 0 || idx >= text.length - 1) return -1
        val key = text.substring(0, idx).trim()
        // 排除時間 (e.g. 10:30) 或 URL (http://) 以及過長的前置子句
        if (key.length > 12 || key.all { it.isDigit() } || text.substring(idx).startsWith("://")) {
            return -1
        }
        return idx
    }
}
