package com.lenswise.app.core.camera

import androidx.camera.core.MeteringPoint
import androidx.camera.core.Preview
import androidx.camera.core.ViewPort
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.StateFlow

/**
 * 相機服務抽象合約。
 *
 * 遵循依賴反轉原則 (DIP) 與介面隔離原則 (ISP)：
 * 1. 隔離底層硬體實作細節 (如 CameraX)，讓領域層與展示層僅依賴此抽象介面。
 * 2. 徹底解除 ViewModel 對 Android Context 與具體 CameraManager 的依賴。
 * 3. 支援純 JVM 單元測試時注入 FakeCameraService。
 */
interface CameraService {

    /**
     * 即時相機硬體狀態（倍率範圍、曝光補償範圍、補光燈狀態）。
     */
    val controlState: StateFlow<CameraControlState>

    /**
     * 綁定相機預覽與拍攝用例至 UI 視口。
     *
     * @param lifecycleOwner 生命週期擁有者
     * @param surfaceProvider PreviewView 提供的表面渲染提供者
     * @param viewPort 與預覽視口幾何同步的 CameraX ViewPort
     * @param viewportAspectRatio 視口實際寬高比 (width / height)
     */
    suspend fun bindPreview(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        viewPort: ViewPort? = null,
        viewportAspectRatio: Float = 0f
    ): Result<Unit>

    /**
     * 觸發拍照並擷取原始相機點陣位元組與拍攝當下視口幾何比。
     */
    suspend fun capturePhoto(): Result<RawCameraCapture>

    /**
     * 設置實體光學／數位變焦倍率（依裝置 minZoomRatio ~ maxZoomRatio）。
     */
    fun setZoomRatio(ratio: Float)

    /**
     * 執行 AF + AE + AWB 三合一對焦測光，並回傳硬體真實對焦結果。
     */
    suspend fun focusAndMeter(meteringPoint: MeteringPoint): FocusStatus

    /**
     * 調整曝光補償索引值（EV）。
     */
    fun setExposureCompensationIndex(index: Int)

    /**
     * 開關常亮補光燈（Torch）。
     */
    fun setTorchEnabled(enabled: Boolean)

    /**
     * 暫時解綁相機 (例如開啟全螢幕相簿時休眠相機，釋放硬體運算資源)。
     */
    fun unbind()

    /**
     * 徹底釋放相機與非同步執行緒資源。
     */
    fun release()
}
