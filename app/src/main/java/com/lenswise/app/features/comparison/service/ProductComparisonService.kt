package com.lenswise.app.features.comparison.service

import android.content.Context
import com.lenswise.app.core.location.LocationService
import com.lenswise.app.core.scanner.BaseScannerService
import com.lenswise.app.domain.model.comparison.ProductComparisonRecord
import com.lenswise.app.domain.model.location.RecordLocation
import com.lenswise.app.features.comparison.data.ComparisonHistoryRepository

/**
 * 商品比對應用服務 (ProductComparisonService)。
 * 繼承 [BaseScannerService]，專職負責串流結束後的多商品本機實體相片存檔、地點注入與歷史倉儲落地。
 */
open class ProductComparisonService(
    historyRepository: ComparisonHistoryRepository,
    locationService: LocationService? = null
) : BaseScannerService<ProductComparisonRecord>(historyRepository, locationService) {

    constructor(
        context: Context,
        historyRepository: ComparisonHistoryRepository,
        locationService: LocationService? = null
    ) : this(historyRepository, locationService)

    override fun transformRecordBeforeSave(
        record: ProductComparisonRecord,
        recordId: String,
        timestamp: Long,
        savedImagePaths: List<String>,
        location: RecordLocation?
    ): ProductComparisonRecord {
        return record.copy(
            id = recordId,
            timestamp = timestamp,
            imagePaths = savedImagePaths,
            location = location
        )
    }
}
