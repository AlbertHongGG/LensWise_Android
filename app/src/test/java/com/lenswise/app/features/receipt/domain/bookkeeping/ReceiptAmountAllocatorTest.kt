package com.lenswise.app.features.receipt.domain.bookkeeping

import com.lenswise.app.domain.model.receipt.ReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ReceiptAmountAllocatorTest {

    @Test
    fun allocate_integerCurrencyWithDiscount_distributesRemainderExactly() {
        // 3 items of 100 each (subtotal 300), discount 10 -> total 290 JPY (0 minor digits)
        // Exact shares: 96.666..., 96.666..., 96.666... -> 97, 97, 96 (sum = 290)
        val items = listOf(
            ReceiptItem("A", "A", 1, 100.0),
            ReceiptItem("B", "B", 1, 100.0),
            ReceiptItem("C", "C", 1, 100.0)
        )
        val allocated = ReceiptAmountAllocator.allocate(
            items = items,
            targetTotal = BigDecimal("290"),
            minorUnitDigits = 0
        )

        assertEquals(listOf(BigDecimal("97"), BigDecimal("97"), BigDecimal("96")), allocated)
        assertEquals(BigDecimal("290"), allocated.fold(BigDecimal.ZERO, BigDecimal::add))
    }

    @Test
    fun allocate_twoDecimalCurrencyWithTaxAndDiscount_matchesTotalCentsExactly() {
        // Items: 10.00, 20.00 (subtotal 30.00), +10% tax (3.00) - 1.50 discount -> total 31.50 USD
        val items = listOf(
            ReceiptItem("Coffee", "咖啡", 1, 10.00),
            ReceiptItem("Cake", "蛋糕", 1, 20.00)
        )
        val allocated = ReceiptAmountAllocator.allocate(
            items = items,
            targetTotal = BigDecimal("31.50"),
            minorUnitDigits = 2
        )

        assertEquals(listOf(BigDecimal("10.50"), BigDecimal("21.00")), allocated)
        assertEquals(0, BigDecimal("31.50").compareTo(allocated.fold(BigDecimal.ZERO, BigDecimal::add)))
    }

    @Test
    fun allocate_oddCentsSplit_guaranteesExactSum() {
        // 3 items of 3.33 (subtotal 9.99), total 10.00 USD
        val items = listOf(
            ReceiptItem("A", "A", 1, 3.33),
            ReceiptItem("B", "B", 1, 3.33),
            ReceiptItem("C", "C", 1, 3.33)
        )
        val allocated = ReceiptAmountAllocator.allocate(
            items = items,
            targetTotal = BigDecimal("10.00"),
            minorUnitDigits = 2
        )

        val sum = allocated.fold(BigDecimal.ZERO, BigDecimal::add)
        assertEquals(0, BigDecimal("10.00").compareTo(sum))
        assertEquals(BigDecimal("3.34"), allocated[0])
        assertEquals(BigDecimal("3.33"), allocated[1])
        assertEquals(BigDecimal("3.33"), allocated[2])
    }

    @Test
    fun allocate_zeroPriceFreebie_remainsZero() {
        val items = listOf(
            ReceiptItem("Main", "主餐", 1, 200.0),
            ReceiptItem("Freebie", "贈品", 1, 0.0),
            ReceiptItem("Drink", "飲料", 1, 100.0)
        )
        val allocated = ReceiptAmountAllocator.allocate(
            items = items,
            targetTotal = BigDecimal("330"),
            minorUnitDigits = 0
        )

        assertEquals(BigDecimal("220"), allocated[0])
        assertEquals(BigDecimal("0"), allocated[1])
        assertEquals(BigDecimal("110"), allocated[2])
    }

    @Test
    fun allocate_emptyItems_returnsEmptyList() {
        val allocated = ReceiptAmountAllocator.allocate(
            items = emptyList(),
            targetTotal = BigDecimal("500"),
            minorUnitDigits = 0
        )
        assertTrue(allocated.isEmpty())
    }
}
