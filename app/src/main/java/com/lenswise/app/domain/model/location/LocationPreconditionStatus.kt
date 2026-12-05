package com.lenswise.app.domain.model.location

/**
 * 執行掃描分析前的定位前置條件檢查結果。
 */
enum class LocationPreconditionStatus {
    /** 使用者尚未開啟「自動記錄拍攝地點」設定 */
    DISABLED,
    /** 設定已開啟、權限與 GPS 均就緒 */
    READY,
    /** 缺少定位權限 */
    PERMISSION_REQUIRED,
    /** 已授權但系統 GPS 總開關未開啟 */
    GPS_DISABLED
}
