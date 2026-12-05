package com.lenswise.app.features.product.service

import android.content.Context
import com.lenswise.app.core.location.LocationService
import com.lenswise.app.core.scanner.BaseScannerService
import com.lenswise.app.domain.model.location.RecordLocation
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.features.product.data.ProductHistoryRepository

/**
 * 商品深度分析應用服務 (ProductLensService)。
 * 繼承 [BaseScannerService]，專職負責串流結束後的本機實體相片存檔、地點注入與歷史倉儲落地。
 */
open class ProductLensService(
    historyRepository: ProductHistoryRepository,
    locationService: LocationService? = null
) : BaseScannerService<ProductLensRecord>(historyRepository, locationService) {

    constructor(
        context: Context,
        historyRepository: ProductHistoryRepository,
        locationService: LocationService? = null
    ) : this(historyRepository, locationService)

    override fun transformRecordBeforeSave(
        record: ProductLensRecord,
        recordId: String,
        timestamp: Long,
        savedImagePaths: List<String>,
        location: RecordLocation?
    ): ProductLensRecord {
        return record.copy(
            id = recordId,
            timestamp = timestamp,
            imagePaths = savedImagePaths,
            location = location
        )
    }
}
