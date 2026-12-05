package com.lenswise.app.features.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lenswise.app.LensWiseApplication
import com.lenswise.app.domain.model.comparison.ProductComparisonRecord
import com.lenswise.app.domain.model.history.HistoryTab
import com.lenswise.app.domain.model.history.IHistoryRecord
import com.lenswise.app.domain.model.menu.MenuScannerRecord
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.comparison.data.ComparisonHistoryRepository
import com.lenswise.app.features.menu.data.MenuHistoryRepository
import com.lenswise.app.features.product.data.ProductHistoryRepository
import com.lenswise.app.features.receipt.data.ReceiptHistoryRepository
import com.lenswise.app.features.receipt.presentation.BookkeepingNotificationReporter
import com.lenswise.app.features.receipt.service.ReceiptBookkeepingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 歷史紀錄畫面 UI 狀態。
 */
data class HistoryUiState(
    val selectedTab: HistoryTab = HistoryTab.RECEIPT,
    val showClearDrawer: Boolean = false
)

/**
 * 統一歷史紀錄視圖模型 (HistoryViewModel)。
 *
 * 核心保證：
 * 1. 強型別頁籤持久化：透過 [HistoryTab] 守護當前選中分頁，杜絕魔術數字與跳回預設頁籤之缺陷。
 * 2. 業務職責單一：收斂四大儲存庫的 Flow 監聽、匯出記帳與刪除抹除操作。
 */
class HistoryViewModel(
    private val receiptRepo: ReceiptHistoryRepository,
    private val productRepo: ProductHistoryRepository,
    private val comparisonRepo: ComparisonHistoryRepository,
    private val menuRepo: MenuHistoryRepository,
    private val bookkeepingService: ReceiptBookkeepingService? = null,
    initialTab: HistoryTab = HistoryTab.RECEIPT,
    scope: CoroutineScope? = null
) : ViewModel() {

    private val vmScope = scope ?: runCatching {
        val s = viewModelScope
        Dispatchers.Main.immediate.isDispatchNeeded(kotlin.coroutines.EmptyCoroutineContext)
        s
    }.getOrElse { CoroutineScope(Dispatchers.Default) }

    private val _uiState = MutableStateFlow(HistoryUiState(selectedTab = initialTab))
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    val receipts: StateFlow<List<ReceiptScannerRecord>> = receiptRepo.receiptsFlow
    val products: StateFlow<List<ProductLensRecord>> = productRepo.productsFlow
    val comparisons: StateFlow<List<ProductComparisonRecord>> = comparisonRepo.comparisonsFlow
    val menus: StateFlow<List<MenuScannerRecord>> = menuRepo.menusFlow

    private val _deletingRecordIds = MutableStateFlow<Set<String>>(emptySet())
    val deletingRecordIds: StateFlow<Set<String>> = _deletingRecordIds.asStateFlow()

    private val _exportingRecordIds = MutableStateFlow<Set<String>>(emptySet())
    val exportingRecordIds: StateFlow<Set<String>> = _exportingRecordIds.asStateFlow()

    fun exportReceipt(record: ReceiptScannerRecord) {
        val exporter = bookkeepingService ?: return
        if (record.id in _exportingRecordIds.value) return
        _exportingRecordIds.update { it + record.id }
        vmScope.launch {
            try {
                val result = exporter.exportReceipt(record)
                BookkeepingNotificationReporter.report(result)
            } finally {
                _exportingRecordIds.update { it - record.id }
            }
        }
    }

    fun selectTab(tab: HistoryTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openClearDrawer() {
        _uiState.update { it.copy(showClearDrawer = true) }
    }

    fun closeClearDrawer() {
        _uiState.update { it.copy(showClearDrawer = false) }
    }

    fun deleteRecord(record: IHistoryRecord) {
        _deletingRecordIds.update { it + record.id }
        vmScope.launch {
            try {
                when (record) {
                    is ReceiptScannerRecord -> receiptRepo.delete(record.id)
                    is ProductLensRecord -> productRepo.delete(record.id)
                    is ProductComparisonRecord -> comparisonRepo.delete(record.id)
                    is MenuScannerRecord -> menuRepo.delete(record.id)
                }
            } finally {
                _deletingRecordIds.update { it - record.id }
            }
        }
    }

    fun clearCurrentTab() {
        vmScope.launch {
            when (_uiState.value.selectedTab) {
                HistoryTab.RECEIPT -> receiptRepo.clearAll()
                HistoryTab.PRODUCT -> productRepo.clearAll()
                HistoryTab.COMPARISON -> comparisonRepo.clearAll()
                HistoryTab.MENU -> menuRepo.clearAll()
            }
            closeClearDrawer()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LensWiseApplication
                HistoryViewModel(
                    receiptRepo = app.receiptHistoryRepository,
                    productRepo = app.productHistoryRepository,
                    comparisonRepo = app.comparisonHistoryRepository,
                    menuRepo = app.menuHistoryRepository,
                    bookkeepingService = app.receiptBookkeepingService
                )
            }
        }
    }
}
