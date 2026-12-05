package com.lenswise.app.domain.model.receipt

import android.os.Parcelable
import com.lenswise.app.core.ai.model.ChatMessage
import com.lenswise.app.core.util.AmountFormatter
import com.lenswise.app.domain.model.history.IHistoryRecord
import com.lenswise.app.domain.model.location.RecordLocation
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * 收據萃取與分析領域核心實體 (ReceiptScannerRecord)。
 * 實作 [IHistoryRecord] 支援統一歷史展示；實作 [Parcelable] 支援 Compose 導航傳遞。
 */
@Serializable
@Parcelize
data class ReceiptScannerRecord(
    override val id: String = UUID.randomUUID().toString(),
    override val timestamp: Long = System.currentTimeMillis(),
    val storeName: String = "",
    val receiptDate: String? = null,
    val currency: String? = null,
    val subtotal: Double = 0.0,
    val items: List<ReceiptItem> = emptyList(),
    val discounts: List<ReceiptFeeItem> = emptyList(),
    val taxes: List<ReceiptFeeItem> = emptyList(),
    val totalAmount: Double = 0.0,
    override val imagePaths: List<String> = emptyList(),
    val chatHistory: List<ChatMessage> = emptyList(),
    val exportedAt: Long? = null,
    override val location: RecordLocation? = null
) : IHistoryRecord, Parcelable {

    @IgnoredOnParcel
    val isExported: Boolean
        get() = exportedAt != null

    @IgnoredOnParcel
    override val displayTitle: String
        get() = storeName.ifBlank { "未知商家" }

    @IgnoredOnParcel
    override val displaySubtitle: String
        get() = if (totalAmount > 0.0) {
            AmountFormatter.formatWithCurrency(currency, totalAmount)
        } else {
            "無金額資訊"
        }

    /**
     * 整張收據購買的總品項件數 (例如 2個蛋糕 + 1杯牛奶 + 1杯奶茶 = 4件)
     */
    val totalItemCount: Int
        get() = items.sumOf { it.safeQuantity }

    /**
     * 依據商品清單、稅金與折扣嚴格計算小計與總額 (Single Source of Truth)：
     * 小計 = 若品項清單非空則以品項累加，否則保留既有小計。
     * 稅金 = 累加所有稅額絕對值 (+)。
     * 折扣 = 累加所有折扣額絕對值並扣除 (-)。
     * 總額 = 小計 + 稅金 - 折扣 (保底 >= 0.0)。
     */
    fun recalculateTotals(): ReceiptScannerRecord {
        val itemsSubtotal = if (items.isNotEmpty()) items.sumOf { it.price } else subtotal
        val taxesSum = taxes.sumOf { kotlin.math.abs(it.amount) }
        val discountsSum = discounts.sumOf { kotlin.math.abs(it.amount) }
        val calculatedTotal = (itemsSubtotal + taxesSum - discountsSum).coerceAtLeast(0.0)
        return copy(
            subtotal = itemsSubtotal,
            totalAmount = calculatedTotal
        )
    }

    companion object {
        fun empty(): ReceiptScannerRecord = ReceiptScannerRecord()
    }
}

/**
 * 收據單一購買品項實體 (ReceiptItem)。
 *
 * @param originalName 原始品名 (例如「フレッシュフルーツケーキ」)
 * @param translatedName 翻譯品名 (例如「鮮奶油水果蛋糕」)
 * @param quantity 購買數量 (例如 2)，保證 >= 1
 * @param price 該品項的小計總金額 (例如 2300.0)
 */
@Serializable
@Parcelize
data class ReceiptItem(
    val originalName: String,
    val translatedName: String,
    val quantity: Int = 1,
    val price: Double
) : Parcelable {

    val safeQuantity: Int
        get() = quantity.coerceAtLeast(1)

    val unitPrice: Double
        get() = price / safeQuantity
}

@Serializable
@Parcelize
data class ReceiptFeeItem(
    val name: String,
    val amount: Double
) : Parcelable
