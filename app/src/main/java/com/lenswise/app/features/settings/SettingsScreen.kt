package com.lenswise.app.features.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lenswise.app.features.settings.components.SettingsDivider
import com.lenswise.app.features.settings.components.SettingsSection
import com.lenswise.app.features.settings.components.SettingsTile
import com.lenswise.app.presentation.components.AppSwitch
import com.lenswise.app.presentation.components.PremiumConfigHeader
import com.lenswise.app.presentation.components.location.LocationPreconditionSheet
import com.lenswise.app.presentation.components.location.LocationSheetMode
import com.lenswise.app.presentation.components.picker.LanguagePickerBottomSheet
import com.lenswise.app.presentation.notification.NotificationController
import com.lenswise.app.presentation.theme.AppColors

/**
 * LensWise 經典偏好設定頁面 (SettingsScreen)。
 * 1:1 還原原版 LensWise 排版與三大分組設計（系統、AI 解析與引擎設定、資料備份與還原），
 * 整合 SAF (Storage Access Framework) 原生 ZIP 歷史與日誌備份匯出/匯入引擎。
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToNotificationLogs: () -> Unit,
    onNavigateToAiLogs: () -> Unit,
    modifier: Modifier = Modifier,
    onConfigureAiEngine: (() -> Unit)? = null,
    onExportBackup: (() -> Unit)? = null,
    onImportBackup: (() -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showLocationPermissionGuide by remember { mutableStateOf(false) }
    var awaitingAppSettingsReturn by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val granted = resultMap.values.any { it }
        if (granted) {
            viewModel.setLocationTaggingEnabled(true)
        } else {
            val activity = context as? Activity
            val permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            if (permanentlyDenied) {
                showLocationPermissionGuide = true
            } else {
                NotificationController.showWarning("需要定位權限才能開啟拍攝地點紀錄")
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val hasPerm = hasLocationPermission(context)
                if (awaitingAppSettingsReturn) {
                    awaitingAppSettingsReturn = false
                    if (hasPerm) {
                        viewModel.setLocationTaggingEnabled(true)
                    }
                } else {
                    viewModel.syncLocationPermission(hasPerm)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // SAF 匯出檔案選擇器 (CreateDocument)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    // SAF 匯入檔案選擇器 (OpenDocument)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    if (showLanguagePicker) {
        LanguagePickerBottomSheet(
            currentLanguage = uiState.targetLanguage,
            onConfirm = { selectedLang ->
                viewModel.setTargetLanguage(selectedLang)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showLocationPermissionGuide) {
        LocationPreconditionSheet(
            mode = LocationSheetMode.PERMISSION_REQUIRED,
            primaryActionText = "前往應用程式設定",
            secondaryActionText = "暫不開啟",
            onPrimaryAction = {
                showLocationPermissionGuide = false
                awaitingAppSettingsReturn = true
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            },
            onSecondaryAction = { showLocationPermissionGuide = false },
            onDismissRequest = { showLocationPermissionGuide = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) AppColors.backgroundDark else AppColors.backgroundLight)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // 1. 頂部標頭與 3D 裝飾 ThinkingOrb
            PremiumConfigHeader(
                title = "偏好設定",
                subtitle = "SYSTEM CONFIGURATION"
            )

            // 2. 第一分組：系統
            SettingsSection(title = "系統") {
                SettingsTile(
                    icon = Icons.Default.DarkMode,
                    iconColor = AppColors.primary,
                    title = "深色模式",
                    trailing = {
                        AppSwitch(
                            checked = uiState.isDarkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) }
                        )
                    }
                )
                SettingsDivider()
                SettingsTile(
                    icon = Icons.Default.History,
                    iconColor = AppColors.primary,
                    title = "通知日誌",
                    onTap = onNavigateToNotificationLogs,
                    trailing = {
                        AppSwitch(
                            checked = uiState.isNotificationLogEnabled,
                            onCheckedChange = { viewModel.setNotificationLogEnabled(it) }
                        )
                    }
                )
                SettingsDivider()
                SettingsTile(
                    icon = Icons.Outlined.LocationOn,
                    iconColor = AppColors.primary,
                    title = "拍攝地點紀錄",
                    subtitle = "掃描時自動標記地點座標",
                    trailing = {
                        AppSwitch(
                            checked = uiState.isLocationTaggingEnabled,
                            onCheckedChange = { wantEnable ->
                                if (!wantEnable) {
                                    viewModel.setLocationTaggingEnabled(false)
                                } else if (hasLocationPermission(context)) {
                                    viewModel.setLocationTaggingEnabled(true)
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        )
                    }
                )
            }

            // 3. 第二分組：AI 解析與引擎設定
            SettingsSection(title = "AI 解析與引擎設定") {
                SettingsTile(
                    icon = Icons.Default.Language,
                    iconColor = AppColors.primary,
                    title = "目標翻譯語言",
                    subtitle = uiState.targetLanguage.displayName,
                    onTap = { showLanguagePicker = true }
                )
                SettingsDivider()
                SettingsTile(
                    icon = Icons.Default.SmartToy,
                    iconColor = AppColors.primary,
                    title = "AI 代理調度中心",
                    onTap = onConfigureAiEngine ?: {
                        NotificationController.showInfo("AI 代理調度中心即將推出")
                    },
                    trailing = {
                        AppSwitch(
                            checked = uiState.isAiAgentEnabled,
                            onCheckedChange = { viewModel.setAiAgentEnabled(it) }
                        )
                    }
                )
                SettingsDivider()
                SettingsTile(
                    icon = Icons.Default.DataObject,
                    iconColor = AppColors.primary,
                    title = "AI 日誌",
                    onTap = onNavigateToAiLogs,
                    trailing = {
                        AppSwitch(
                            checked = uiState.isApiLogEnabled,
                            onCheckedChange = { viewModel.setApiLogEnabled(it) }
                        )
                    }
                )
            }

            // 4. 第三分組：資料備份與還原 (1:1 復刻 LensWise backup_settings_section)
            SettingsSection(title = "資料備份與還原") {
                val isExporting = uiState.backupState.isExporting
                val isImporting = uiState.backupState.isImporting
                val isBusy = uiState.backupState.isInProgress

                SettingsTile(
                    icon = Icons.Default.UploadFile,
                    iconColor = AppColors.primary,
                    title = "匯出歷史紀錄",
                    subtitle = if (isExporting) "正在打包匯出..." else "打包為 ZIP 檔",
                    enabled = !isImporting,
                    trailing = if (isExporting) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AppColors.primary,
                                strokeWidth = 2.dp
                            )
                        }
                    } else null,
                    onTap = onExportBackup ?: {
                        if (!isBusy) {
                            exportLauncher.launch(viewModel.getDefaultBackupFileName())
                        }
                    }
                )
                SettingsDivider()
                SettingsTile(
                    icon = Icons.Default.SettingsBackupRestore,
                    iconColor = AppColors.primary,
                    title = "匯入歷史紀錄",
                    subtitle = if (isImporting) "正在解壓還原..." else "從 ZIP 檔還原",
                    enabled = !isExporting,
                    trailing = if (isImporting) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AppColors.primary,
                                strokeWidth = 2.dp
                            )
                        }
                    } else null,
                    onTap = onImportBackup ?: {
                        if (!isBusy) {
                            importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}
