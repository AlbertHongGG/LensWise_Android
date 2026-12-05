package com.lenswise.app.features.receipt.data.bookkeeping

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * EquityTracker 收據匯入整合協定常數（Protocol v4）。
 */
object EquityTrackerProtocol {
    const val TARGET_AUTHORITY = "com.jasonhong.equitytracker.receipt.import"
    const val METHOD_IMPORT_BATCH = "import_receipts_batch"
    const val SCHEMA_VERSION = 4

    const val KEY_SCHEMA_VERSION = "schema_version"
    const val KEY_PAYLOADS_JSON = "payloads_json"
    const val KEY_IMPORT_MODE = "import_mode"
    const val KEY_SOURCE_APP = "source_app"

    const val KEY_STATUS = "status"
    const val KEY_ERROR_MESSAGE = "error_message"
    const val KEY_RESULTS_JSON = "results_json"

    const val IMPORT_MODE_FORCE_INSERT = "FORCE_INSERT"
    const val STATUS_OK = "OK"
}

@Serializable
data class EquityTrackerMerchantInfoDto(
    @SerialName("name") val name: String? = null,
    @SerialName("taxId") val taxId: String? = null,
    @SerialName("address") val address: String? = null
)

@Serializable
data class EquityTrackerReceiptItemDto(
    @SerialName("name") val name: String,
    @SerialName("amount") val amount: String,
    @SerialName("quantity") val quantity: Int = 1
)

@Serializable
data class EquityTrackerReceiptPayloadDto(
    @SerialName("idempotencyKey") val idempotencyKey: String? = null,
    @SerialName("title") val title: String,
    @SerialName("currency") val currency: String,
    @SerialName("merchantInfo") val merchantInfo: EquityTrackerMerchantInfoDto? = null,
    @SerialName("date") val date: String,
    @SerialName("items") val items: List<EquityTrackerReceiptItemDto>
)
