package com.lenswise.app.domain.model.product

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

/**
 * 動態品類專業資訊區塊 (ProductDetailSection)。
 * 由 AI 依商品所屬品類動態產出最具決策價值的專業維度（例如「有效成分」、「用法與用量」、「材質組成」、「核心規格」等）。
 */
@Serializable
@Parcelize
data class ProductDetailSection(
    val title: String,
    val items: List<String> = emptyList()
) : Parcelable
