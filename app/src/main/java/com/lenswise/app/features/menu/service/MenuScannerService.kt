package com.lenswise.app.features.menu.service

import android.content.Context
import com.lenswise.app.core.location.LocationService
import com.lenswise.app.core.scanner.BaseScannerService
import com.lenswise.app.domain.model.location.RecordLocation
import com.lenswise.app.domain.model.menu.MenuScannerRecord
import com.lenswise.app.features.menu.data.MenuHistoryRepository

/**
 * 菜單掃描應用服務 (MenuScannerService)。
 * 繼承 [BaseScannerService]，專職負責串流結束後的菜單本機實體相片存檔、地點注入與歷史倉儲落地。
 */
open class MenuScannerService(
    historyRepository: MenuHistoryRepository,
    locationService: LocationService? = null
) : BaseScannerService<MenuScannerRecord>(historyRepository, locationService) {

    constructor(
        context: Context,
        historyRepository: MenuHistoryRepository,
        locationService: LocationService? = null
    ) : this(historyRepository, locationService)

    override fun transformRecordBeforeSave(
        record: MenuScannerRecord,
        recordId: String,
        timestamp: Long,
        savedImagePaths: List<String>,
        location: RecordLocation?
    ): MenuScannerRecord {
        return record.copy(
            id = recordId,
            timestamp = timestamp,
            imagePaths = savedImagePaths,
            location = location
        )
    }
}
