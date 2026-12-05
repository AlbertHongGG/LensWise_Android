package com.lenswise.app.features.receipt.domain.bookkeeping

import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord

/**
 * 收據外部記帳匯出結果。
 */
sealed interface BookkeepingExportResult {
    data class Success(val insertedCount: Int, val exportedAt: Long) : BookkeepingExportResult
    data class UnsupportedCurrency(val currencyCode: String?) : BookkeepingExportResult
    data object ZeroTotalAmount : BookkeepingExportResult
    data class Failure(val message: String) : BookkeepingExportResult
}

/**
 * 外部記帳目標抽象閘道 (ReceiptBookkeepingGateway)。
 * 隔離 Android IPC 實作細節，讓協調服務與單元測試完全脫離 Android 平台依賴。
 */
interface ReceiptBookkeepingGateway {
    suspend fun exportReceipt(record: ReceiptScannerRecord): BookkeepingExportResult
}
