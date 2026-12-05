package com.lenswise.app.core.scanner

import com.lenswise.app.core.location.LocationService
import com.lenswise.app.domain.model.location.LocationPreconditionStatus
import com.lenswise.app.domain.model.location.RecordLocation
import com.lenswise.app.domain.model.product.ProductLensRecord
import com.lenswise.app.features.product.data.ProductHistoryRepository
import com.lenswise.app.features.product.service.ProductLensService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BaseScannerServiceLocationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveCompletedRecord_whenLocationAvailable_persistsLocation() = runBlocking {
        val repo = ProductHistoryRepository(tempFolder.root)
        val expectedLoc = RecordLocation(latitude = 35.170915, longitude = 136.881537)
        val fakeLocService = object : LocationService {
            override fun checkPrecondition() = LocationPreconditionStatus.READY
            override suspend fun captureCurrentLocation() = expectedLoc
        }
        val service = ProductLensService(repo, fakeLocService)

        val saved = service.saveCompletedRecord(ProductLensRecord(id = "prod-loc-1", productName = "抹茶"), emptyList())

        assertEquals(expectedLoc, saved.location)
        assertEquals(expectedLoc, repo.getById("prod-loc-1")?.location)
    }

    @Test
    fun saveCompletedRecord_whenLocationNull_persistsWithoutLocation() = runBlocking {
        val repo = ProductHistoryRepository(tempFolder.root)
        val fakeLocService = object : LocationService {
            override fun checkPrecondition() = LocationPreconditionStatus.DISABLED
            override suspend fun captureCurrentLocation(): RecordLocation? = null
        }
        val service = ProductLensService(repo, fakeLocService)

        val saved = service.saveCompletedRecord(ProductLensRecord(id = "prod-loc-2", productName = "紅茶"), emptyList())

        assertNull(saved.location)
        assertNull(repo.getById("prod-loc-2")?.location)
    }
}
