package com.lenswise.app.features.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.lenswise.app.LensWiseApplication
import com.lenswise.app.core.camera.CameraService
import com.lenswise.app.core.media.MediaAccessManager
import com.lenswise.app.domain.model.location.LocationPreconditionStatus
import com.lenswise.app.features.scanner.components.CameraGestureMath
import com.lenswise.app.features.scanner.components.CameraViewfinder
import com.lenswise.app.features.scanner.components.ScannerBottomControls
import com.lenswise.app.features.scanner.components.ScannerTopBar
import com.lenswise.app.features.scanner.gallery.CustomGalleryBottomSheet
import com.lenswise.app.features.scanner.gallery.GalleryPickerViewModel
import com.lenswise.app.presentation.components.location.LocationPreconditionSheet
import com.lenswise.app.presentation.components.location.LocationSheetMode
import com.lenswise.app.presentation.notification.NotificationController
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToViewer: () -> Unit,
    onStartAnalysis: (com.lenswise.app.domain.scanner.ScannerMode, List<com.lenswise.app.core.image.AppImageEntity>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsState()
    val cameraService: CameraService = remember { LensWiseApplication.instance.cameraService }
    val locationService = remember { LensWiseApplication.instance.locationService }
    val cameraControlState by cameraService.controlState.collectAsState()
    val hazeState = remember { HazeState() }
    var showCustomGallery by remember { mutableStateOf(false) }
    var pendingLocationSheet by remember { mutableStateOf<LocationSheetMode?>(null) }

    var isZoomGestureActive by remember { mutableStateOf(false) }
    var zoomPillVisible by remember { mutableStateOf(false) }
    val shutterFlashAlpha = remember { Animatable(0f) }

    LaunchedEffect(isZoomGestureActive, cameraControlState.zoomRatio) {
        if (isZoomGestureActive || !CameraGestureMath.isDefaultZoom(cameraControlState.zoomRatio)) {
            zoomPillVisible = true
        } else if (zoomPillVisible) {
            delay(1200)
            zoomPillVisible = false
        }
    }

    LaunchedEffect(uiState.isCapturing) {
        if (uiState.isCapturing) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shutterFlashAlpha.snapTo(0.45f)
            shutterFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 120))
        }
    }

    // 提前在背景預熱相簿狀態與首屏微縮圖 (0ms 開窗瞬顯)
    val galleryPickerViewModel: GalleryPickerViewModel = viewModel(factory = GalleryPickerViewModel.Factory)

    // 1. 相機權限請求器
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            NotificationController.showSuccess("相機授權成功")
        } else {
            NotificationController.showError("需要相機權限才能進行即時取景與拍攝")
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 2. 媒體相簿權限請求器 (統一委託 MediaAccessManager 跨版本管理)
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        if (MediaAccessManager.isPermissionGranted(resultMap)) {
            showCustomGallery = true
        } else {
            NotificationController.showError("需要相簿讀取權限才能挑選照片")
        }
    }

    // 3. 定位權限與系統 GPS 設定返回重檢器
    val gpsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        when (locationService.checkPrecondition()) {
            LocationPreconditionStatus.READY,
            LocationPreconditionStatus.DISABLED -> {
                pendingLocationSheet = null
                viewModel.triggerAnalysis(onStartAnalysis)
            }
            LocationPreconditionStatus.GPS_DISABLED -> {
                NotificationController.showWarning("GPS 定位仍未開啟")
            }
            LocationPreconditionStatus.PERMISSION_REQUIRED -> {
                pendingLocationSheet = LocationSheetMode.PERMISSION_REQUIRED
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        when (locationService.checkPrecondition()) {
            LocationPreconditionStatus.READY,
            LocationPreconditionStatus.DISABLED -> {
                pendingLocationSheet = null
                viewModel.triggerAnalysis(onStartAnalysis)
            }
            LocationPreconditionStatus.GPS_DISABLED -> {
                pendingLocationSheet = LocationSheetMode.GPS_DISABLED
            }
            LocationPreconditionStatus.PERMISSION_REQUIRED -> {
                NotificationController.showWarning("未取得定位權限，可選擇略過地點直接分析")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. 全螢幕相機視口 (相簿開啟時自動休眠 unbind，100% 釋放 45% CPU/GPU 算力予相簿滑動)
        CameraViewfinder(
            cameraService = cameraService,
            isActive = !showCustomGallery,
            onZoomGestureActiveChanged = { isZoomGestureActive = it },
            modifier = Modifier
                .fillMaxSize()
                .haze(hazeState)
        )

        if (shutterFlashAlpha.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = shutterFlashAlpha.value))
            )
        }

        // 2. 頂部列 (設定與歷史紀錄入口)
        ScannerTopBar(
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToHistory = onNavigateToHistory,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 3. 底部綜合控制區塊 (倍率膠囊、發光分析按鈕、快門三鍵列、模式切換膠囊)
        ScannerBottomControls(
            uiState = uiState,
            zoomPillVisible = zoomPillVisible,
            zoomRatio = cameraControlState.zoomRatio,
            onResetZoom = { cameraService.setZoomRatio(1.0f) },
            hazeState = hazeState,
            onTakeShutter = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    viewModel.takePicture()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPickGallery = {
                if (MediaAccessManager.hasPermission(context)) {
                    showCustomGallery = true
                } else {
                    mediaPermissionLauncher.launch(MediaAccessManager.getRequiredPermissions())
                }
            },
            onOpenViewer = onNavigateToViewer,
            onTriggerAnalysis = {
                if (!uiState.canTriggerAnalysis) {
                    viewModel.triggerAnalysis(onStartAnalysis)
                } else {
                    when (locationService.checkPrecondition()) {
                        LocationPreconditionStatus.READY,
                        LocationPreconditionStatus.DISABLED -> viewModel.triggerAnalysis(onStartAnalysis)
                        LocationPreconditionStatus.GPS_DISABLED -> {
                            pendingLocationSheet = LocationSheetMode.GPS_DISABLED
                        }
                        LocationPreconditionStatus.PERMISSION_REQUIRED -> {
                            pendingLocationSheet = LocationSheetMode.PERMISSION_REQUIRED
                        }
                    }
                }
            },
            onSelectMode = { viewModel.setMode(it) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 4. 高效能自製相簿選擇器底部彈窗 (零卡頓、日期分組、多選勾選遮罩)
        if (showCustomGallery) {
            CustomGalleryBottomSheet(
                onDismiss = { showCustomGallery = false },
                onConfirmSelection = { uris ->
                    viewModel.onImagesPicked(uris)
                },
                viewModel = galleryPickerViewModel
            )
        }

        // 5. 分析前 GPS / 定位權限守門面板
        val sheetMode = pendingLocationSheet
        if (sheetMode != null) {
            LocationPreconditionSheet(
                mode = sheetMode,
                primaryActionText = if (sheetMode == LocationSheetMode.GPS_DISABLED) "前往開啟定位" else "授予定位權限",
                secondaryActionText = "略過地點，直接分析",
                onPrimaryAction = {
                    if (sheetMode == LocationSheetMode.GPS_DISABLED) {
                        gpsSettingsLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onSecondaryAction = {
                    pendingLocationSheet = null
                    viewModel.triggerAnalysis(onStartAnalysis)
                },
                onDismissRequest = { pendingLocationSheet = null }
            )
        }
    }
}

