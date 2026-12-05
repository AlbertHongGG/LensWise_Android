package com.lenswise.app.domain.model.location

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

/**
 * 掃描紀錄拍攝地點值物件 (RecordLocation)。
 * 僅儲存精簡經緯度，不依賴反向地理編碼或網路連線。
 */
@Serializable
@Parcelize
data class RecordLocation(
    val latitude: Double,
    val longitude: Double
) : Parcelable
