package com.lenswise.app.presentation.navigation.model

import android.os.Parcelable
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

/**
 * LensWise 全域導航路由模型。
 * 純粹描述導航目的地、參數與手勢行為契約，實例身分交由 [NavEntry.id] 管理。
 * 繼承 Parcelable 確保 Android 系統生命週期切換 (onSaveInstanceState) 零崩潰。
 */
sealed interface AppRoute : Parcelable {
    val isSwipeBackEnabled: Boolean get() = true

    /** 主相機掃描核心主畫面 (ScannerScreen) */
    @Parcelize
    data object Scanner : AppRoute

    /** 設定畫面 (SettingsScreen) */
    @Parcelize
    data object Settings : AppRoute

    /** 歷史紀錄畫面 (HistoryScreen) */
    @Parcelize
    data object History : AppRoute

    /** 已捕獲/選取照片全螢幕檢視與刪除畫面 (CapturedImageViewerScreen) - 唯一禁用右滑返回介面 */
    @Parcelize
    data object CapturedViewer : AppRoute {
        @IgnoredOnParcel
        override val isSwipeBackEnabled: Boolean = false
    }

    /** 系統通知日誌畫面 (SystemNotificationLogScreen) */
    @Parcelize
    data object NotificationLog : AppRoute

    /** AI / API 請求日誌畫面 (AiLogViewerScreen) */
    @Parcelize
    data object ApiLog : AppRoute

    /** API 日誌詳細 JSON 檢視畫面 (ApiLogDetailScreen) */
    @Parcelize
    data class ApiLogDetail(val logId: String) : AppRoute

    /** 收據 AI 萃取等待處理畫面 (ReceiptProcessingScreen) */
    @Parcelize
    data class ReceiptProcessing(
        val images: List<com.lenswise.app.core.image.AppImageEntity>
    ) : AppRoute

    /** 收據結果與串流漸進展開畫面 (ReceiptDetailScreen) */
    @Parcelize
    data class ReceiptDetail(
        val record: com.lenswise.app.domain.model.receipt.ReceiptScannerRecord,
        val isLiveSession: Boolean = false
    ) : AppRoute

    /** 商品深度分析等待處理畫面 (ProductProcessingScreen) */
    @Parcelize
    data class ProductProcessing(
        val images: List<com.lenswise.app.core.image.AppImageEntity>
    ) : AppRoute

    /** 商品深度分析詳情與結果畫面 (ProductDetailScreen) */
    @Parcelize
    data class ProductDetail(
        val record: com.lenswise.app.domain.model.product.ProductLensRecord,
        val isLiveSession: Boolean = false
    ) : AppRoute

    /** 商品比對等待處理畫面 (ComparisonProcessingScreen) */
    @Parcelize
    data class ComparisonProcessing(
        val images: List<com.lenswise.app.core.image.AppImageEntity>
    ) : AppRoute

    /** 商品比對結果與矩陣看板畫面 (ComparisonResultScreen) */
    @Parcelize
    data class ComparisonResult(
        val record: com.lenswise.app.domain.model.comparison.ProductComparisonRecord,
        val isLiveSession: Boolean = false
    ) : AppRoute

    /** 菜單掃描等待處理畫面 (MenuProcessingScreen) */
    @Parcelize
    data class MenuProcessing(
        val images: List<com.lenswise.app.core.image.AppImageEntity>
    ) : AppRoute

    /** 菜單掃描與翻譯結果畫面 (MenuResultScreen) */
    @Parcelize
    data class MenuResult(
        val record: com.lenswise.app.domain.model.menu.MenuScannerRecord,
        val isLiveSession: Boolean = false
    ) : AppRoute

    /** AI 代理調度中心畫面 (AiDispatchCenterScreen) */
    @Parcelize
    data object AiDispatchCenter : AppRoute
}
