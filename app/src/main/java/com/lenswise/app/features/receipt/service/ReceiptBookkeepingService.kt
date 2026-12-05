package com.lenswise.app.features.receipt.service

import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.receipt.data.ReceiptHistoryRepository
import com.lenswise.app.features.receipt.domain.bookkeeping.BookkeepingExportResult
import com.lenswise.app.features.receipt.domain.bookkeeping.ReceiptBookkeepingGateway

/**
 * 收據外部記帳協調服務 (ReceiptBookkeepingService)。
 * 負責呼叫 [ReceiptBookkeepingGateway] 執行記帳，並在成功後將 `exportedAt` 持久化至 [ReceiptHistoryRepository]。
 */
class ReceiptBookkeepingService(
    private val gateway: ReceiptBookkeepingGateway,
    private val historyRepository: ReceiptHistoryRepository
) {
    suspend fun exportReceipt(record: ReceiptScannerRecord): BookkeepingExportResult {
        val result = gateway.exportReceipt(record)
        if (result is BookkeepingExportResult.Success) {
            val latest = historyRepository.getById(record.id) ?: record
            historyRepository.save(latest.copy(exportedAt = result.exportedAt))
        }
        return result
    }
}
