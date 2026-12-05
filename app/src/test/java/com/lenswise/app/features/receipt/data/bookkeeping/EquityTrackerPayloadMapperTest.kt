package com.lenswise.app.features.receipt.data.bookkeeping

import com.lenswise.app.domain.model.receipt.ReceiptFeeItem
import com.lenswise.app.domain.model.receipt.ReceiptItem
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZoneId

class EquityTrackerPayloadMapperTest {

    @Test
    fun map_jpyReceiptWithTaxAndDiscount_allocatesExactTotalAndFormatsTranslatedWithOriginal() {
        val record = ReceiptScannerRecord(
            id = "rec-001",
            timestamp = 1733400000000L,
            storeName = "唐吉訶德",
            receiptDate = "2026-12-05 14:30",
            currency = "jpy",
            subtotal = 1000.0,
            items = listOf(
                ReceiptItem("抹茶菓子", "抹茶點心", 2, 600.0),
                ReceiptItem("緑茶", "綠茶", 1, 400.0)
            ),
            discounts = listOf(ReceiptFeeItem("會員折扣", 100.0)),
            taxes = listOf(ReceiptFeeItem("消費稅 10%", 90.0)),
            totalAmount = 990.0
        )

        val result = EquityTrackerPayloadMapper.map(record)
        assertTrue(result is EquityTrackerPayloadMappingResult.Success)
        val payload = (result as EquityTrackerPayloadMappingResult.Success).payload

        assertEquals("rec-001", payload.idempotencyKey)
        assertEquals("唐吉訶德", payload.title)
        assertEquals("JPY", payload.currency)
        assertEquals("唐吉訶德", payload.merchantInfo?.name)
        assertEquals("2026-12-05T14:30:00", payload.date)
        assertEquals(2, payload.items.size)

        assertEquals("抹茶點心 (抹茶菓子)", payload.items[0].name)
        assertEquals(2, payload.items[0].quantity)
        assertEquals("594", payload.items[0].amount)

        assertEquals("綠茶 (緑茶)", payload.items[1].name)
        assertEquals(1, payload.items[1].quantity)
        assertEquals("396", payload.items[1].amount)

        val totalSum = payload.items.sumOf { BigDecimal(it.amount).toInt() }
        assertEquals(990, totalSum)
    }

    @Test
    fun map_sameTranslatedAndOriginalName_doesNotDuplicateWithParentheses() {
        val record = ReceiptScannerRecord(
            id = "rec-002",
            storeName = "7-ELEVEN",
            receiptDate = "2026-12-05",
            currency = "TWD",
            items = listOf(ReceiptItem("御飯糰", "御飯糰", 1, 35.0)),
            totalAmount = 35.0
        )

        val result = EquityTrackerPayloadMapper.map(record) as EquityTrackerPayloadMappingResult.Success
        assertEquals("御飯糰", result.payload.items[0].name)
        assertEquals("2026-12-05T00:00:00", result.payload.date)
    }

    @Test
    fun map_missingReceiptDate_fallsBackToRecordTimestamp() {
        val ts = 1733400000000L
        val record = ReceiptScannerRecord(
            id = "rec-003",
            timestamp = ts,
            storeName = "Cafe",
            receiptDate = null,
            currency = "USD",
            items = listOf(ReceiptItem("Latte", "拿鐵", 1, 5.50)),
            totalAmount = 5.50
        )

        val result = EquityTrackerPayloadMapper.map(record) as EquityTrackerPayloadMappingResult.Success
        val expectedDate = EquityTrackerPayloadMapper.formatIsoDate(null, ts, ZoneId.systemDefault())
        assertEquals(expectedDate, result.payload.date)
        assertEquals("5.50", result.payload.items[0].amount)
    }

    @Test
    fun map_emptyItemsWithPositiveTotal_fallsBackToSingleSummaryItem() {
        val record = ReceiptScannerRecord(
            id = "rec-004",
            storeName = "商店街小店",
            receiptDate = "2026-12-05 10:00",
            currency = "TWD",
            items = emptyList(),
            totalAmount = 250.0
        )

        val result = EquityTrackerPayloadMapper.map(record) as EquityTrackerPayloadMappingResult.Success
        assertEquals(1, result.payload.items.size)
        assertEquals("商店街小店", result.payload.items[0].name)
        assertEquals("250", result.payload.items[0].amount)
        assertEquals(1, result.payload.items[0].quantity)
    }

    @Test
    fun map_unsupportedCurrency_returnsUnsupportedCurrency() {
        val record = ReceiptScannerRecord(
            id = "rec-005",
            storeName = "Pho Shop",
            currency = "VND",
            items = listOf(ReceiptItem("Pho", "河粉", 1, 50000.0)),
            totalAmount = 50000.0
        )

        val result = EquityTrackerPayloadMapper.map(record)
        assertTrue(result is EquityTrackerPayloadMappingResult.UnsupportedCurrency)
    }

    @Test
    fun map_zeroTotal_returnsZeroTotalAmount() {
        val record = ReceiptScannerRecord(
            id = "rec-006",
            storeName = "Store",
            currency = "TWD",
            items = listOf(ReceiptItem("Item", "品項", 1, 100.0)),
            discounts = listOf(ReceiptFeeItem("全額折抵", 100.0)),
            totalAmount = 0.0
        )

        val result = EquityTrackerPayloadMapper.map(record)
        assertEquals(EquityTrackerPayloadMappingResult.ZeroTotalAmount, result)
    }
}
