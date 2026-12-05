package com.lenswise.app.domain.model.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.ui.graphics.vector.ImageVector
import com.lenswise.app.domain.scanner.ScannerMode

/**
 * 強型別歷史紀錄分頁枚舉 (HistoryTab)。
 * 取代散落的整數索引 (0..3) 與獨立配置類別，作為導航、ViewModel 與 UI 的單一真相來源。
 */
enum class HistoryTab(
    val id: String,
    val tabName: String,
    val tabIcon: ImageVector,
    val emptyStateTitle: String,
    val emptyStateDescription: String,
    val emptyStateIcon: ImageVector
) {
    RECEIPT(
        id = "receipt",
        tabName = "收據",
        tabIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        emptyStateTitle = "尚無發票帳目紀錄",
        emptyStateDescription = "尚未儲存任何發票明細",
        emptyStateIcon = Icons.AutoMirrored.Filled.ReceiptLong
    ),
    PRODUCT(
        id = "product",
        tabName = "商品",
        tabIcon = Icons.Default.QrCodeScanner,
        emptyStateTitle = "尚無商品解析紀錄",
        emptyStateDescription = "尚未儲存任何商品特徵",
        emptyStateIcon = Icons.Default.QrCodeScanner
    ),
    COMPARISON(
        id = "comparison",
        tabName = "對比",
        tabIcon = Icons.AutoMirrored.Filled.CompareArrows,
        emptyStateTitle = "尚無商品對比紀錄",
        emptyStateDescription = "尚未儲存任何商品對比",
        emptyStateIcon = Icons.AutoMirrored.Filled.CompareArrows
    ),
    MENU(
        id = "menu",
        tabName = "菜單",
        tabIcon = Icons.Default.RestaurantMenu,
        emptyStateTitle = "尚無菜單解析紀錄",
        emptyStateDescription = "尚未儲存任何菜單紀錄",
        emptyStateIcon = Icons.Default.RestaurantMenu
    )
}

fun ScannerMode.toHistoryTab(): HistoryTab = when (this) {
    ScannerMode.RECEIPT -> HistoryTab.RECEIPT
    ScannerMode.PRODUCT -> HistoryTab.PRODUCT
    ScannerMode.COMPARISON -> HistoryTab.COMPARISON
    ScannerMode.MENU -> HistoryTab.MENU
}
