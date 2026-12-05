package com.lenswise.app.features.receipt.data.bookkeeping

import android.content.Context
import android.net.Uri
import android.os.Bundle
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.receipt.domain.bookkeeping.BookkeepingExportResult
import com.lenswise.app.features.receipt.domain.bookkeeping.ReceiptBookkeepingGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray

/**
 * 透過 Android ContentProvider.call() 與 EquityTracker 進行無頭記帳 IPC 通訊 (Protocol v4)。
 */
class AndroidEquityTrackerGateway(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
) : ReceiptBookkeepingGateway {

    override suspend fun exportReceipt(record: ReceiptScannerRecord): BookkeepingExportResult =
        withContext(Dispatchers.IO) {
            val payload = when (val mapped = EquityTrackerPayloadMapper.map(record)) {
                is EquityTrackerPayloadMappingResult.UnsupportedCurrency ->
                    return@withContext BookkeepingExportResult.UnsupportedCurrency(mapped.currencyCode)
                EquityTrackerPayloadMappingResult.ZeroTotalAmount ->
                    return@withContext BookkeepingExportResult.ZeroTotalAmount
                is EquityTrackerPayloadMappingResult.Success -> mapped.payload
            }

            val providerUri = Uri.parse("content://${EquityTrackerProtocol.TARGET_AUTHORITY}")
            val extras = Bundle().apply {
                putInt(EquityTrackerProtocol.KEY_SCHEMA_VERSION, EquityTrackerProtocol.SCHEMA_VERSION)
                putString(EquityTrackerProtocol.KEY_PAYLOADS_JSON, json.encodeToString(listOf(payload)))
                putString(EquityTrackerProtocol.KEY_IMPORT_MODE, EquityTrackerProtocol.IMPORT_MODE_FORCE_INSERT)
                putString(EquityTrackerProtocol.KEY_SOURCE_APP, context.packageName)
            }

            val response = try {
                context.contentResolver.call(
                    providerUri,
                    EquityTrackerProtocol.METHOD_IMPORT_BATCH,
                    null,
                    extras
                )
            } catch (_: SecurityException) {
                return@withContext BookkeepingExportResult.Failure(
                    "跨 App 匯入權限驗證失敗，請確認兩支 App 使用相同簽章"
                )
            } catch (_: IllegalArgumentException) {
                return@withContext BookkeepingExportResult.Failure(
                    "尚未安裝 EquityTracker 或記帳軟體版本過舊"
                )
            } catch (e: Exception) {
                return@withContext BookkeepingExportResult.Failure(
                    "呼叫 EquityTracker 失敗：${e.message ?: "未知錯誤"}"
                )
            }

            if (response == null) {
                return@withContext BookkeepingExportResult.Failure("無法連線至 EquityTracker 匯入服務")
            }

            val status = response.getString(EquityTrackerProtocol.KEY_STATUS)
            if (status != EquityTrackerProtocol.STATUS_OK) {
                val errorMsg = response.getString(EquityTrackerProtocol.KEY_ERROR_MESSAGE)
                    ?: "EquityTracker 拒絕本次匯入"
                return@withContext BookkeepingExportResult.Failure(errorMsg)
            }

            val resultsJson = response.getString(EquityTrackerProtocol.KEY_RESULTS_JSON)
                ?: return@withContext BookkeepingExportResult.Failure("EquityTracker 回執格式缺失")

            parseSingleBatchResult(resultsJson)
        }

    private fun parseSingleBatchResult(resultsJson: String): BookkeepingExportResult {
        return try {
            val array = JSONArray(resultsJson)
            if (array.length() == 0) {
                return BookkeepingExportResult.Failure("未收到記帳軟體回執")
            }
            val itemObj = array.getJSONObject(0)
            val itemStatus = itemObj.optString("status", "FAILED")
            val insertedCount = itemObj.optInt("insertedCount", 0)
            val errorMsg = if (itemObj.isNull("error")) null else itemObj.optString("error")

            when (itemStatus) {
                "IMPORTED", "ALREADY_EXISTS" -> BookkeepingExportResult.Success(
                    insertedCount = insertedCount,
                    exportedAt = System.currentTimeMillis()
                )
                else -> BookkeepingExportResult.Failure(errorMsg ?: "寫入失敗")
            }
        } catch (e: Exception) {
            BookkeepingExportResult.Failure("解析 EquityTracker 回執失敗：${e.message}")
        }
    }
}
