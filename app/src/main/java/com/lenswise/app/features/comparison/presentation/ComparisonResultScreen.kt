package com.lenswise.app.features.comparison.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.lenswise.app.core.image.SessionImageResolver
import com.lenswise.app.core.scanner.ScanAnalysisStatus
import com.lenswise.app.domain.model.comparison.ProductComparisonRecord
import com.lenswise.app.features.comparison.agent.ComparisonChatPrompts
import com.lenswise.app.features.comparison.presentation.components.AiVerdictBottomSheet
import com.lenswise.app.features.comparison.presentation.components.ComparisonContenderHeader
import com.lenswise.app.features.comparison.presentation.components.ComparisonContendersDrawer
import com.lenswise.app.features.comparison.presentation.components.ComparisonDimensionPager
import com.lenswise.app.features.comparison.presentation.components.ComparisonImmersiveStage
import com.lenswise.app.features.comparison.presentation.components.ReplaceContenderBottomSheet
import com.lenswise.app.features.comparison.presentation.components.SwapContenderSlot
import com.lenswise.app.presentation.components.GlassActionButton
import com.lenswise.app.presentation.components.chat.AiChatBottomSheet

/**
 * 商品比對結果畫面 (ComparisonResultScreen)。
 *
 * 沉浸式層疊視覺架構：
 * - 頂部 44% 滿版左右雙圖舞台，套用 Haze 即時高斯模糊取樣。
 * - 38% 高度起交疊 32dp 圓角主卡，依序呈現獨立膠囊列、24sp 主題大標題、降階雙語品名（含中軸細線）、
 *   0.8dp 水平細線與無框單維度輪播。
 * - 右上角懸浮毛玻璃按鈕群（AI 推薦總結、產品圖鑑、AI 深度探討）。
 */
@Composable
fun ComparisonResultScreen(
    record: ProductComparisonRecord,
    viewModel: ProductComparisonViewModel? = null,
    isLiveSession: Boolean = false,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val state = viewModel?.uiState?.collectAsState()?.value
    val isStreaming = isLiveSession && (state?.status == ScanAnalysisStatus.STREAMING)

    var localRecord by remember(record) { mutableStateOf(record) }

    val effectiveRecord = if (isLiveSession && state != null) {
        state.record
    } else {
        localRecord
    }

    var leftIndex by remember { mutableIntStateOf(0) }
    var rightIndex by remember { mutableIntStateOf(1) }
    var selectedSwapCandidate by remember { mutableIntStateOf(-1) }
    var showVerdictSheet by remember { mutableStateOf(false) }
    var showContendersSheet by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }

    val capturedImages = state?.capturedImages ?: viewModel?.uiState?.value?.capturedImages
    val imageResolver = remember(effectiveRecord.imagePaths, capturedImages) {
        SessionImageResolver(
            memoryImages = capturedImages,
            imagePaths = effectiveRecord.imagePaths
        )
    }

    val totalProductCount = maxOf(imageResolver.count, effectiveRecord.products.size)
    val getImageModel: (Int) -> Any? = remember(imageResolver) {
        { idx -> imageResolver.resolveFile(idx) }
    }

    val hazeState = remember { HazeState() }

    DisposableEffect(isLiveSession) {
        onDispose {
            if (isLiveSession) {
                viewModel?.reset()
            }
        }
    }

    val bgColor = if (isDark) Color(0xFF121212) else Color(0xFFF8F9FA)
    val leftProduct = effectiveRecord.products.getOrNull(leftIndex)
    val rightProduct = effectiveRecord.products.getOrNull(rightIndex)

    Scaffold(
        containerColor = bgColor,
        modifier = modifier.fillMaxSize()
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. 頂部 44% 高度沉浸式滿版雙圖舞台
            val topStageHeight = screenHeight * 0.44f
            val cardTopOffset = screenHeight * 0.38f
            val cardOverlapHeight = topStageHeight - cardTopOffset

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topStageHeight)
                    .haze(state = hazeState)
            ) {
                ComparisonImmersiveStage(
                    leftImageModel = getImageModel(leftIndex),
                    rightImageModel = getImageModel(rightIndex),
                    leftContentDescription = leftProduct?.translatedName.orEmpty(),
                    rightContentDescription = rightProduct?.translatedName.orEmpty(),
                    canSwitchContenders = totalProductCount > 2,
                    onStageClick = { showContendersSheet = true },
                    cardOverlapHeight = cardOverlapHeight,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. 38% 高度起交疊之 32dp 圓角主卡
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = cardTopOffset)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.12f)
                    )
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(bgColor)
                    .padding(top = 24.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ComparisonContenderHeader(
                        title = effectiveRecord.title,
                        totalProductCount = totalProductCount,
                        leftTranslatedName = leftProduct?.translatedName.orEmpty(),
                        leftOriginalName = leftProduct?.originalName.orEmpty(),
                        rightTranslatedName = rightProduct?.translatedName.orEmpty(),
                        rightOriginalName = rightProduct?.originalName.orEmpty(),
                        isStreaming = isStreaming,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    ComparisonDimensionPager(
                        record = effectiveRecord,
                        leftIndex = leftIndex,
                        rightIndex = rightIndex,
                        isStreaming = isStreaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            // 3. 右上角浮動毛玻璃按鈕群
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 16.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassActionButton(
                    icon = Icons.Outlined.Summarize,
                    contentDescription = "AI 推薦總結",
                    onClick = { showVerdictSheet = true },
                    hazeState = hazeState
                )

                if (totalProductCount > 2) {
                    GlassActionButton(
                        icon = Icons.Outlined.ViewCarousel,
                        contentDescription = "產品圖鑑",
                        onClick = { showContendersSheet = true },
                        hazeState = hazeState
                    )
                }

                GlassActionButton(
                    icon = Icons.Default.AutoAwesome,
                    contentDescription = "AI 深度探討",
                    onClick = { showChatSheet = true },
                    hazeState = hazeState
                )
            }

            // 4. 產品圖鑑抽屜
            if (showContendersSheet) {
                ComparisonContendersDrawer(
                    record = effectiveRecord,
                    leftIndex = leftIndex,
                    rightIndex = rightIndex,
                    getImageModel = getImageModel,
                    onProductTapped = { candidateIdx ->
                        if (candidateIdx != leftIndex && candidateIdx != rightIndex) {
                            showContendersSheet = false
                            selectedSwapCandidate = candidateIdx
                        }
                    },
                    onDismissRequest = { showContendersSheet = false }
                )
            }

            // 5. 替換對手雙選項面板
            if (selectedSwapCandidate >= 0) {
                fun buildSlot(index: Int): SwapContenderSlot {
                    val product = effectiveRecord.products.getOrNull(index)
                    val name = product?.let { it.translatedName.ifBlank { it.originalName } }.orEmpty()
                    return SwapContenderSlot(name = name, imageModel = getImageModel(index))
                }

                ReplaceContenderBottomSheet(
                    target = buildSlot(selectedSwapCandidate),
                    left = buildSlot(leftIndex),
                    right = buildSlot(rightIndex),
                    onSwapLeft = {
                        leftIndex = selectedSwapCandidate
                        selectedSwapCandidate = -1
                    },
                    onSwapRight = {
                        rightIndex = selectedSwapCandidate
                        selectedSwapCandidate = -1
                    },
                    onDismissRequest = { selectedSwapCandidate = -1 }
                )
            }

            // 6. AI 推薦總結抽屜
            if (showVerdictSheet) {
                AiVerdictBottomSheet(
                    summary = effectiveRecord.summary,
                    onDismissRequest = { showVerdictSheet = false }
                )
            }

            // 7. AI 深度對話顧問抽屜
            if (showChatSheet) {
                val chatAgent = viewModel?.createChatAgent()
                AiChatBottomSheet(
                    title = "比對顧問",
                    initialMessage = ComparisonChatPrompts.getInitialMessage(),
                    initialMessages = effectiveRecord.chatHistory,
                    systemContextPrompt = ComparisonChatPrompts.buildSystemPrompt(effectiveRecord),
                    onSendMessage = { request ->
                        chatAgent?.executeStream(request)
                            ?: kotlinx.coroutines.flow.flowOf("AI 比對顧問暫未就緒，請稍後重試。")
                    },
                    onMessagesUpdated = { updatedMessages ->
                        val updated = effectiveRecord.copy(chatHistory = updatedMessages)
                        localRecord = updated
                        viewModel?.updateAndPersistRecord(updated)
                    },
                    onDismissRequest = { showChatSheet = false }
                )
            }
        }
    }
}
