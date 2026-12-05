package com.lenswise.app.features.receipt.presentation

import com.lenswise.app.features.receipt.domain.bookkeeping.BookkeepingExportResult
import com.lenswise.app.presentation.notification.NotificationController

/**
 * 統一將 [BookkeepingExportResult] 映射至全域單一槽位通知 Toast。
 */
object BookkeepingNotificationReporter {

    fun report(result: BookkeepingExportResult) {
        when (result) {
            is BookkeepingExportResult.Success -> {
                NotificationController.showSuccess("已匯入 EquityTracker（共 ${result.insertedCount} 筆品項）")
            }
            is BookkeepingExportResult.UnsupportedCurrency -> {
                NotificationController.showWarning("EquityTracker 尚未支援此幣別")
            }
            BookkeepingExportResult.ZeroTotalAmount -> {
                NotificationController.showWarning("收據總額為 0，無法記帳")
            }
            is BookkeepingExportResult.Failure -> {
                NotificationController.showError(result.message)
            }
        }
    }
}
