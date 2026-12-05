package com.lenswise.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.lenswise.app.core.media.CoilGalleryPreloadManager
import com.lenswise.app.core.media.DiskThumbnailCacheRepository
import com.lenswise.app.core.media.GalleryPreloadManager
import com.lenswise.app.core.media.GalleryThumbnailFetcher
import com.lenswise.app.core.media.MediaAssetKeyer
import com.lenswise.app.core.media.MediaStoreThumbnailFetcher
import com.lenswise.app.core.media.ThumbnailCacheRepository

class LensWiseApplication : Application(), ImageLoaderFactory {

    companion object {
        lateinit var instance: LensWiseApplication
            private set
    }

    val thumbnailCacheRepository: ThumbnailCacheRepository by lazy {
        DiskThumbnailCacheRepository(this)
    }

    val galleryPreloadManager: GalleryPreloadManager by lazy {
        CoilGalleryPreloadManager(this, coil.Coil.imageLoader(this))
    }

    val backupRestoreManager: com.lenswise.app.core.backup.BackupRestoreManager by lazy {
        com.lenswise.app.core.backup.BackupRestoreManager.createDefault(this)
    }

    lateinit var notificationLogManager: com.lenswise.app.core.logging.NotificationLogManager
        private set
    lateinit var apiLogManager: com.lenswise.app.core.logging.ApiLogManager
        private set
    lateinit var receiptHistoryRepository: com.lenswise.app.features.receipt.data.ReceiptHistoryRepository
        private set
    lateinit var productHistoryRepository: com.lenswise.app.features.product.data.ProductHistoryRepository
        private set
    lateinit var comparisonHistoryRepository: com.lenswise.app.features.comparison.data.ComparisonHistoryRepository
        private set
    lateinit var menuHistoryRepository: com.lenswise.app.features.menu.data.MenuHistoryRepository
        private set
    lateinit var aiConfigRepository: com.lenswise.app.features.ai.config.AiConfigRepository
        private set
    lateinit var capturedImageRepository: com.lenswise.app.core.image.CapturedImageRepository
        private set
    lateinit var cameraService: com.lenswise.app.core.camera.CameraService
        private set
    lateinit var imageProcessingService: com.lenswise.app.core.image.ImageProcessingService
        private set
    lateinit var captureAndProcessImageUseCase: com.lenswise.app.domain.scanner.CaptureAndProcessImageUseCase
        private set
    lateinit var receiptBookkeepingService: com.lenswise.app.features.receipt.service.ReceiptBookkeepingService
        private set
    lateinit var settingsPreferencesRepository: com.lenswise.app.core.storage.SettingsPreferencesRepository
        private set
    lateinit var locationService: com.lenswise.app.core.location.LocationService
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        notificationLogManager = com.lenswise.app.core.logging.NotificationLogManager(this)
        apiLogManager = com.lenswise.app.core.logging.ApiLogManager(this)
        receiptHistoryRepository = com.lenswise.app.features.receipt.data.ReceiptHistoryRepository(this)
        productHistoryRepository = com.lenswise.app.features.product.data.ProductHistoryRepository(this)
        comparisonHistoryRepository = com.lenswise.app.features.comparison.data.ComparisonHistoryRepository(this)
        menuHistoryRepository = com.lenswise.app.features.menu.data.MenuHistoryRepository(this)
        aiConfigRepository = com.lenswise.app.features.ai.config.AiConfigRepository(this)
        capturedImageRepository = com.lenswise.app.core.image.DefaultCapturedImageRepository()
        cameraService = com.lenswise.app.core.camera.CameraXServiceImpl(this)
        imageProcessingService = com.lenswise.app.core.image.DefaultImageProcessingService(this)
        captureAndProcessImageUseCase = com.lenswise.app.domain.scanner.CaptureAndProcessImageUseCase(
            cameraService = cameraService,
            imageProcessingService = imageProcessingService,
            capturedImageRepository = capturedImageRepository
        )
        receiptBookkeepingService = com.lenswise.app.features.receipt.service.ReceiptBookkeepingService(
            gateway = com.lenswise.app.features.receipt.data.bookkeeping.AndroidEquityTrackerGateway(this),
            historyRepository = receiptHistoryRepository
        )
        settingsPreferencesRepository = com.lenswise.app.core.storage.SettingsPreferencesRepository(this)
        locationService = com.lenswise.app.core.location.AndroidLocationService(
            appContext = this,
            preferencesDataSource = settingsPreferencesRepository
        )

        com.lenswise.app.presentation.notification.NotificationController.addListener { type, message ->
            notificationLogManager.logNotification(type, message)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(MediaAssetKeyer())
                add(GalleryThumbnailFetcher.Factory(this@LensWiseApplication, thumbnailCacheRepository))
                add(MediaStoreThumbnailFetcher.Factory(this@LensWiseApplication))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }
}
