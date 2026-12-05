package com.lenswise.app.domain.model.product

import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * 商品品類語意列舉 (ProductCategory)。
 * 封裝全品類的線傳識別碼、顯示名稱、詳情抽屜標題與警語區標題。
 */
@Serializable
enum class ProductCategory(
    val wireValue: String,
    val displayName: String,
    val detailSheetTitle: String,
    val cautionSectionTitle: String
) {
    FOOD(
        wireValue = "FOOD",
        displayName = "食品飲料",
        detailSheetTitle = "成分與飲食資訊",
        cautionSectionTitle = "過敏原與飲食警示"
    ),
    MEDICINE(
        wireValue = "MEDICINE",
        displayName = "藥品保健",
        detailSheetTitle = "藥品成分與用藥須知",
        cautionSectionTitle = "用藥禁忌與警示"
    ),
    COSMETIC(
        wireValue = "COSMETIC",
        displayName = "美妝保養",
        detailSheetTitle = "成分與使用方式",
        cautionSectionTitle = "膚質與成分警示"
    ),
    APPAREL(
        wireValue = "APPAREL",
        displayName = "服飾鞋包",
        detailSheetTitle = "材質與洗滌保養",
        cautionSectionTitle = "保養與穿著注意事項"
    ),
    ELECTRONICS_TOOL(
        wireValue = "ELECTRONICS_TOOL",
        displayName = "電器工具",
        detailSheetTitle = "規格與使用重點",
        cautionSectionTitle = "安全與規格警示"
    ),
    HOUSEHOLD(
        wireValue = "HOUSEHOLD",
        displayName = "生活用品",
        detailSheetTitle = "規格與使用說明",
        cautionSectionTitle = "使用注意事項"
    ),
    GENERAL(
        wireValue = "GENERAL",
        displayName = "一般商品",
        detailSheetTitle = "規格與關鍵資訊",
        cautionSectionTitle = "重要注意事項"
    );

    companion object {
        fun fromWireValue(raw: String?): ProductCategory {
            val normalized = raw?.trim()?.uppercase(Locale.US)?.ifEmpty { null } ?: return GENERAL
            return entries.firstOrNull { it.wireValue == normalized } ?: GENERAL
        }
    }
}
