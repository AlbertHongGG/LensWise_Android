package com.lenswise.app.domain.model.product

import android.os.Parcelable
import com.lenswise.app.core.ai.model.ChatMessage
import com.lenswise.app.domain.model.history.IHistoryRecord
import com.lenswise.app.domain.model.location.RecordLocation
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * 商品深度分析領域核心實體 (ProductLensRecord)。
 * 採用全品類通用語意骨架 + 動態專業區塊設計，支援食品、藥品、美妝、服飾、電器工具與任意日用品。
 */
@Serializable
@Parcelize
data class ProductLensRecord(
    override val id: String = UUID.randomUUID().toString(),
    override val timestamp: Long = System.currentTimeMillis(),
    val category: ProductCategory = ProductCategory.GENERAL,
    val productName: String = "",
    val originalName: String = "",
    val brand: String = "",
    val origin: String = "",
    val summary: String = "",
    val cautions: List<String> = emptyList(),
    val detailSections: List<ProductDetailSection> = emptyList(),
    val whenRecommended: List<String> = emptyList(),
    val whenNotRecommended: List<String> = emptyList(),
    override val imagePaths: List<String> = emptyList(),
    val chatHistory: List<ChatMessage> = emptyList(),
    override val location: RecordLocation? = null
) : IHistoryRecord, Parcelable {

    override val displayTitle: String
        get() = productName.ifBlank { originalName.ifBlank { "未知商品" } }

    override val displaySubtitle: String
        get() = brand.ifBlank { category.displayName }

    companion object {
        fun empty(): ProductLensRecord = ProductLensRecord()
    }
}
