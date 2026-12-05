package com.lenswise.app.features.history

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lenswise.app.domain.model.comparison.ProductComparisonRecord
import com.lenswise.app.domain.model.history.HistoryTab
import com.lenswise.app.domain.model.history.IHistoryRecord
import com.lenswise.app.domain.model.menu.MenuScannerRecord
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.history.components.ComparisonHistoryCard
import com.lenswise.app.features.history.components.MenuHistoryCard
import com.lenswise.app.features.history.components.ProductHistoryCard
import com.lenswise.app.features.history.components.ReceiptHistoryCard
import com.lenswise.app.features.history.presentation.HistoryViewModel
import com.lenswise.app.presentation.components.LensWisePillTabBar
import com.lenswise.app.presentation.components.PremiumEmptyState
import com.lenswise.app.presentation.components.SwipeToConfirmDrawer
import com.lenswise.app.presentation.components.trash.DragDropTrashContainer
import com.lenswise.app.presentation.components.trash.DragDropTrashState
import com.lenswise.app.presentation.components.trash.GlassmorphicTrashControl
import com.lenswise.app.presentation.components.trash.draggableToTrash
import com.lenswise.app.presentation.components.trash.rememberDragDropTrashState
import com.lenswise.app.presentation.theme.AppColors

/**
 * 統一歷史紀錄畫面 (HistoryScreen)。
 *
 * 架構保證：
 * 1. 各分頁保有獨立且具穩定 Key 的 [LazyListState]，無論進入詳情頁返回或切換分頁皆精準保留捲動位置。
 * 2. 以強型別 [HistoryTab] 驅動分頁切換與空狀態呈現。
 * 3. 以泛型 [HistoryRecordList] 收斂列表渲染、長按拖曳刪除與動畫邏輯。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel? = null,
    onNavigateToReceiptDetail: (ReceiptScannerRecord) -> Unit = {},
    onNavigateToProductDetail: (ProductLensRecord) -> Unit = {},
    onNavigateToComparisonResult: (ProductComparisonRecord) -> Unit = {},
    onNavigateToMenuResult: (MenuScannerRecord) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val vm: HistoryViewModel = viewModel ?: viewModel(factory = HistoryViewModel.Factory)
    val uiState by vm.uiState.collectAsState()
    val selectedTab = uiState.selectedTab
    val dragDropState = rememberDragDropTrashState<IHistoryRecord>()

    val tabs = HistoryTab.entries
    val listStates = tabs.associateWith { tab ->
        key(tab.id) { rememberLazyListState() }
    }

    val receipts by vm.receipts.collectAsState()
    val products by vm.products.collectAsState()
    val comparisons by vm.comparisons.collectAsState()
    val menus by vm.menus.collectAsState()
    val deletingRecordIds by vm.deletingRecordIds.collectAsState()
    val exportingRecordIds by vm.exportingRecordIds.collectAsState()

    val visibleReceipts = remember(receipts, deletingRecordIds) {
        receipts.filter { it.id !in deletingRecordIds }
    }
    val visibleProducts = remember(products, deletingRecordIds) {
        products.filter { it.id !in deletingRecordIds }
    }
    val visibleComparisons = remember(comparisons, deletingRecordIds) {
        comparisons.filter { it.id !in deletingRecordIds }
    }
    val visibleMenus = remember(menus, deletingRecordIds) {
        menus.filter { it.id !in deletingRecordIds }
    }

    val hasActiveRecords = when (selectedTab) {
        HistoryTab.RECEIPT -> visibleReceipts.isNotEmpty()
        HistoryTab.PRODUCT -> visibleProducts.isNotEmpty()
        HistoryTab.COMPARISON -> visibleComparisons.isNotEmpty()
        HistoryTab.MENU -> visibleMenus.isNotEmpty()
    }

    if (uiState.showClearDrawer) {
        SwipeToConfirmDrawer(
            title = "CLEAR ${selectedTab.tabName.uppercase()} HISTORY",
            onConfirm = { vm.clearCurrentTab() },
            onDismiss = { vm.closeClearDrawer() }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) AppColors.backgroundDark else AppColors.backgroundLight)
            .statusBarsPadding()
    ) {
        DragDropTrashContainer(
            state = dragDropState,
            onDropOnTrash = { item -> vm.deleteRecord(item) }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LensWisePillTabBar(
                    items = tabs,
                    selectedIndex = selectedTab.ordinal,
                    onItemSelected = { index ->
                        tabs.getOrNull(index)?.let(vm::selectTab)
                    },
                    itemTitle = { it.tabName },
                    itemIcon = { it.tabIcon }
                )

                Box(modifier = Modifier.weight(1f)) {
                    val activeListState = listStates.getValue(selectedTab)
                    when (selectedTab) {
                        HistoryTab.RECEIPT -> {
                            HistoryRecordList(
                                tab = selectedTab,
                                records = visibleReceipts,
                                listState = activeListState,
                                dragDropState = dragDropState,
                                cardContent = { record, cardModifier ->
                                    ReceiptHistoryCard(
                                        record = record,
                                        isExporting = record.id in exportingRecordIds,
                                        onBookkeepingClick = { vm.exportReceipt(record) },
                                        onClick = { onNavigateToReceiptDetail(record) },
                                        modifier = cardModifier
                                    )
                                },
                                dragFeedback = { record ->
                                    ReceiptHistoryCard(record = record)
                                }
                            )
                        }
                        HistoryTab.PRODUCT -> {
                            HistoryRecordList(
                                tab = selectedTab,
                                records = visibleProducts,
                                listState = activeListState,
                                dragDropState = dragDropState,
                                cardContent = { record, cardModifier ->
                                    ProductHistoryCard(
                                        record = record,
                                        onClick = { onNavigateToProductDetail(record) },
                                        modifier = cardModifier
                                    )
                                },
                                dragFeedback = { record ->
                                    ProductHistoryCard(record = record)
                                }
                            )
                        }
                        HistoryTab.COMPARISON -> {
                            HistoryRecordList(
                                tab = selectedTab,
                                records = visibleComparisons,
                                listState = activeListState,
                                dragDropState = dragDropState,
                                cardContent = { record, cardModifier ->
                                    ComparisonHistoryCard(
                                        record = record,
                                        onClick = { onNavigateToComparisonResult(record) },
                                        modifier = cardModifier
                                    )
                                },
                                dragFeedback = { record ->
                                    ComparisonHistoryCard(record = record)
                                }
                            )
                        }
                        HistoryTab.MENU -> {
                            HistoryRecordList(
                                tab = selectedTab,
                                records = visibleMenus,
                                listState = activeListState,
                                dragDropState = dragDropState,
                                cardContent = { record, cardModifier ->
                                    MenuHistoryCard(
                                        record = record,
                                        onClick = { onNavigateToMenuResult(record) },
                                        modifier = cardModifier
                                    )
                                },
                                dragFeedback = { record ->
                                    MenuHistoryCard(record = record)
                                }
                            )
                        }
                    }
                }
            }

            if (hasActiveRecords) {
                GlassmorphicTrashControl(
                    onClick = { vm.openClearDrawer() },
                    isHovering = dragDropState.isHoveringTrash,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onGloballyPositioned { coordinates ->
                            dragDropState.trashBoundsInWindow = coordinates.boundsInWindow()
                        }
                )
            }
        }
    }
}

@Composable
private fun <T : IHistoryRecord> HistoryRecordList(
    tab: HistoryTab,
    records: List<T>,
    listState: LazyListState,
    dragDropState: DragDropTrashState<IHistoryRecord>,
    cardContent: @Composable (record: T, modifier: Modifier) -> Unit,
    dragFeedback: @Composable (record: T) -> Unit
) {
    if (records.isEmpty()) {
        PremiumEmptyState(
            icon = tab.emptyStateIcon,
            title = tab.emptyStateTitle,
            description = tab.emptyStateDescription
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
    ) {
        items(records, key = { it.id }) { record ->
            val isBeingDragged = dragDropState.isDragging && dragDropState.activeItem?.id == record.id
            cardContent(
                record,
                Modifier
                    .animateItem()
                    .alpha(if (isBeingDragged) 0.3f else 1.0f)
                    .draggableToTrash(
                        item = record,
                        state = dragDropState,
                        feedback = { dragFeedback(record) }
                    )
            )
        }
    }
}
