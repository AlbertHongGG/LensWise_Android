package com.lenswise.app.features.receipt.data.bookkeeping

import com.lenswise.app.domain.model.currency.CurrencySpec
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.receipt.domain.bookkeeping.ReceiptAmountAllocator
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface EquityTrackerPayloadMappingResult {
    data class Success(val payload: EquityTrackerReceiptPayloadDto) : EquityTrackerPayloadMappingResult
    data class UnsupportedCurrency(val currencyCode: String?) : EquityTrackerPayloadMappingResult
    data object ZeroTotalAmount : EquityTrackerPayloadMappingResult
}

/**
 * 將 [ReceiptScannerRecord] 轉換為 EquityTracker Protocol v4 Payload 的純領域映射器。
 */
object EquityTrackerPayloadMapper {

    private const val DEFAULT_TITLE = "收據消費"
    private const val DEFAULT_ITEM_NAME = "一般品項"

    private val ISO_LOCAL_DATE_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun map(record: ReceiptScannerRecord): EquityTrackerPayloadMappingResult {
        val currencyDef = CurrencySpec.resolveEquityTrackerSupported(record.currency)
            ?: return EquityTrackerPayloadMappingResult.UnsupportedCurrency(record.currency)

        if (record.totalAmount <= 0.0) {
            return EquityTrackerPayloadMappingResult.ZeroTotalAmount
        }

        val targetTotal = BigDecimal.valueOf(record.totalAmount)
            .setScale(currencyDef.minorUnitDigits, RoundingMode.HALF_UP)

        if (targetTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return EquityTrackerPayloadMappingResult.ZeroTotalAmount
        }

        val normalizedStoreName = record.storeName.trim().ifEmpty { null }
        val title = normalizedStoreName ?: DEFAULT_TITLE
        val merchantInfo = normalizedStoreName?.let {
            EquityTrackerMerchantInfoDto(name = it)
        }

        val allocatedAmounts = ReceiptAmountAllocator.allocate(
            items = record.items,
            targetTotal = targetTotal,
            minorUnitDigits = currencyDef.minorUnitDigits
        )

        val dtoItems = if (allocatedAmounts.isEmpty()) {
            listOf(
                EquityTrackerReceiptItemDto(
                    name = title,
                    amount = targetTotal.toPlainString(),
                    quantity = 1
                )
            )
        } else {
            record.items.mapIndexed { index, item ->
                EquityTrackerReceiptItemDto(
                    name = formatItemName(item.translatedName, item.originalName),
                    amount = allocatedAmounts[index].toPlainString(),
                    quantity = item.safeQuantity
                )
            }
        }

        val isoDate = formatIsoDate(
            receiptDate = record.receiptDate,
            fallbackTimestampMs = record.timestamp
        )

        val payload = EquityTrackerReceiptPayloadDto(
            idempotencyKey = record.id.trim().ifEmpty { null },
            title = title,
            currency = currencyDef.code,
            merchantInfo = merchantInfo,
            date = isoDate,
            items = dtoItems
        )
        return EquityTrackerPayloadMappingResult.Success(payload)
    }

    internal fun formatItemName(translatedName: String, originalName: String): String {
        val translated = translatedName.trim()
        val original = originalName.trim()
        return when {
            translated.isNotEmpty() && original.isNotEmpty() && !translated.equals(original, ignoreCase = true) ->
                "$translated ($original)"
            translated.isNotEmpty() -> translated
            original.isNotEmpty() -> original
            else -> DEFAULT_ITEM_NAME
        }
    }

    internal fun formatIsoDate(
        receiptDate: String?,
        fallbackTimestampMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val raw = receiptDate?.trim().orEmpty()
        if (raw.isNotEmpty()) {
            val normalized = raw.replace("/", "-")
            when {
                // yyyy-MM-ddTHH:mm:ss or yyyy-MM-ddTHH:mm:ss.SSS
                Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?$""").matches(normalized) ->
                    return normalized
                // yyyy-MM-dd HH:mm:ss
                Regex("""^\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}$""").matches(normalized) ->
                    return normalized.replaceFirst(Regex("""\s+"""), "T")
                // yyyy-MM-dd HH:mm
                Regex("""^\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}$""").matches(normalized) ->
                    return normalized.replaceFirst(Regex("""\s+"""), "T") + ":00"
                // yyyy-MM-dd
                Regex("""^\d{4}-\d{2}-\d{2}$""").matches(normalized) ->
                    return "${normalized}T00:00:00"
            }
        }

        return Instant.ofEpochMilli(fallbackTimestampMs)
            .atZone(zoneId)
            .toLocalDateTime()
            .format(ISO_LOCAL_DATE_TIME_FORMATTER)
    }
}
