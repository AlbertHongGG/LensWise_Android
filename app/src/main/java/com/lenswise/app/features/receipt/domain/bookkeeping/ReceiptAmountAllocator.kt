package com.lenswise.app.features.receipt.domain.bookkeeping

import com.lenswise.app.domain.model.receipt.ReceiptItem
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * 收據品項金額數學分攤引擎 (ReceiptAmountAllocator)。
 *
 * 將整張收據的稅金與折扣透過「最大餘數法 (Largest Remainder Method)」
 * 按各品項金額比例精確分攤至各品項，保證所有分攤後品項之最小單位整數加總
 * 100% 嚴格等於目標總額 [targetTotal]。
 */
object ReceiptAmountAllocator {

    private val MATH_CONTEXT = MathContext.DECIMAL128

    /**
     * 計算每個 [ReceiptItem] 分攤稅金與折扣後的主要單位金額（如 `"97"`、`"12.50"`）。
     *
     * @return 與 [items] 一一對應的分攤金額列表；若 [items] 為空或無正值品項則回傳空列表。
     */
    fun allocate(
        items: List<ReceiptItem>,
        targetTotal: BigDecimal,
        minorUnitDigits: Int
    ): List<BigDecimal> {
        if (items.isEmpty()) return emptyList()
        require(minorUnitDigits >= 0) { "minorUnitDigits must be non-negative" }

        val targetMinor = targetTotal
            .setScale(minorUnitDigits, RoundingMode.HALF_UP)
            .movePointRight(minorUnitDigits)
            .longValueExact()

        if (targetMinor <= 0L) {
            val zero = BigDecimal.ZERO.setScale(minorUnitDigits)
            return List(items.size) { zero }
        }

        val itemPrices = items.map { item ->
            BigDecimal.valueOf(item.price.coerceAtLeast(0.0))
        }
        val subtotal = itemPrices.fold(BigDecimal.ZERO) { acc, price -> acc.add(price) }
        if (subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return emptyList()
        }

        val targetMinorDec = BigDecimal.valueOf(targetMinor)
        val baseMinors = LongArray(items.size)
        val remainders = ArrayList<IndexedRemainder>(items.size)

        for (i in items.indices) {
            val price = itemPrices[i]
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                baseMinors[i] = 0L
                continue
            }
            val exactShare = targetMinorDec.multiply(price, MATH_CONTEXT)
                .divide(subtotal, MATH_CONTEXT)
            val floorShare = exactShare.setScale(0, RoundingMode.FLOOR)
            baseMinors[i] = floorShare.longValueExact()
            val remainder = exactShare.subtract(floorShare)
            remainders.add(IndexedRemainder(index = i, remainder = remainder))
        }

        val distributedMinor = baseMinors.sum()
        val remainingUnits = (targetMinor - distributedMinor).toInt()
        if (remainingUnits > 0 && remainders.isNotEmpty()) {
            remainders.sortWith(
                compareByDescending<IndexedRemainder> { it.remainder }
                    .thenBy { it.index }
            )
            for (k in 0 until remainingUnits) {
                val targetIndex = remainders[k % remainders.size].index
                baseMinors[targetIndex] += 1L
            }
        }

        return baseMinors.map { minor ->
            BigDecimal.valueOf(minor).movePointLeft(minorUnitDigits)
        }
    }

    private data class IndexedRemainder(
        val index: Int,
        val remainder: BigDecimal
    )
}
