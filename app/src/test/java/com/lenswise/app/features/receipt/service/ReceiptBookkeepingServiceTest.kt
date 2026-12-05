package com.lenswise.app.features.receipt.service

import com.lenswise.app.domain.model.receipt.ReceiptItem
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.receipt.data.ReceiptHistoryRepository
import com.lenswise.app.features.receipt.domain.bookkeeping.BookkeepingExportResult
import com.lenswise.app.features.receipt.domain.bookkeeping.ReceiptBookkeepingGateway
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReceiptBookkeepingServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun exportReceipt_onSuccess_persistsExportedAtInHistoryRepository() = runBlocking {
        val repo = ReceiptHistoryRepository(tempFolder.root)
        val record = ReceiptScannerRecord(
            id = "rec-success",
            storeName = "Test Store",
            currency = "TWD",
            items = listOf(ReceiptItem("Tea", "茶", 1, 50.0)),
            totalAmount = 50.0
        )
        repo.save(record)

        val fakeGateway = object : ReceiptBookkeepingGateway {
            override suspend fun exportReceipt(record: ReceiptScannerRecord): BookkeepingExportResult {
                return BookkeepingExportResult.Success(insertedCount = 1, exportedAt = 1733401234567L)
            }
        }

        val service = ReceiptBookkeepingService(fakeGateway, repo)
        val result = service.exportReceipt(record)

        assertEquals(BookkeepingExportResult.Success(1, 1733401234567L), result)
        val persisted = repo.getById("rec-success")
        assertNotNull(persisted)
        assertEquals(1733401234567L, persisted?.exportedAt)
    }

    @Test
    fun exportReceipt_onFailure_doesNotMarkExported() = runBlocking {
        val repo = ReceiptHistoryRepository(tempFolder.root)
        val record = ReceiptScannerRecord(
            id = "rec-fail",
            storeName = "Test Store",
            currency = "VND",
            items = listOf(ReceiptItem("Pho", "河粉", 1, 50000.0)),
            totalAmount = 50000.0
        )
        repo.save(record)

        val fakeGateway = object : ReceiptBookkeepingGateway {
            override suspend fun exportReceipt(record: ReceiptScannerRecord): BookkeepingExportResult {
                return BookkeepingExportResult.UnsupportedCurrency("VND")
            }
        }

        val service = ReceiptBookkeepingService(fakeGateway, repo)
        val result = service.exportReceipt(record)

        assertEquals(BookkeepingExportResult.UnsupportedCurrency("VND"), result)
        val persisted = repo.getById("rec-fail")
        assertNull(persisted?.exportedAt)
    }
}
