package com.lenswise.app.core.location

import com.lenswise.app.domain.model.location.LocationPreconditionStatus
import com.lenswise.app.domain.model.location.RecordLocation

/**
 * 掃描地點定位抽象服務契約 (LocationService)。
 * 隔離 Android 定位硬體依賴，支援純 JVM 單元測試與無痛降級。
 */
interface LocationService {

    /**
     * 檢查定位前置條件（偏好開關、系統授權、系統 GPS 總開關）。
     */
    fun checkPrecondition(): LocationPreconditionStatus

    /**
     * 非阻塞擷取當前經緯度座標；若未授權、未開啟 GPS 或逾時則靜默回傳 null。
     */
    suspend fun captureCurrentLocation(): RecordLocation?
}
