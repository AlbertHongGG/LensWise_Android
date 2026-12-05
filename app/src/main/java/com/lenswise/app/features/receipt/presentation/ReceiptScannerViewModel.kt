package com.lenswise.app.features.receipt.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lenswise.app.LensWiseApplication
import com.lenswise.app.core.ai.agent.IScannerAgent
import com.lenswise.app.core.ai.agent.UniversalChatAgent
import com.lenswise.app.core.ai.provider.AiProviderFactory
import com.lenswise.app.core.image.AppImageEntity
import com.lenswise.app.core.image.CapturedImageRepository
import com.lenswise.app.core.scanner.BaseScannerViewModel
import com.lenswise.app.core.storage.SettingsPreferencesRepository
import com.lenswise.app.domain.model.receipt.ReceiptScannerRecord
import com.lenswise.app.features.receipt.agent.ReceiptScannerAgent
import com.lenswise.app.features.receipt.domain.IReceiptScannerAgent
import com.lenswise.app.features.receipt.domain.bookkeeping.BookkeepingExportResult
import com.lenswise.app.features.receipt.service.ReceiptBookkeepingService
import com.lenswise.app.features.receipt.service.ReceiptScannerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReceiptScannerViewModel(
    private val agentFactory: () -> IReceiptScannerAgent,
    service: ReceiptScannerService,
    private val bookkeepingService: ReceiptBookkeepingService? = null,
    chatAgentFactory: (() -> UniversalChatAgent)? = null,
    capturedImageRepository: CapturedImageRepository? = null,
    scope: CoroutineScope? = null
) : BaseScannerViewModel<ReceiptScannerRecord>(
    service = service,
    capturedImageRepository = capturedImageRepository,
    chatAgentFactory = chatAgentFactory,
    scope = scope
) {
    override val logTag: String = "ReceiptScannerVM"
    override val featureName: String = "收據"

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    override fun createEmptyRecord(): ReceiptScannerRecord = ReceiptScannerRecord.empty()

    override fun resolveAgent(): IScannerAgent<ReceiptScannerRecord> = agentFactory()

    // Secondary constructor for testing
    constructor(
        agent: IReceiptScannerAgent,
        service: ReceiptScannerService,
        capturedImageRepository: CapturedImageRepository? = null,
        scope: CoroutineScope? = null,
        bookkeepingService: ReceiptBookkeepingService? = null
    ) : this(
        agentFactory = { agent },
        service = service,
        bookkeepingService = bookkeepingService,
        chatAgentFactory = null,
        capturedImageRepository = capturedImageRepository,
        scope = scope
    )

    fun analyzeReceipt(images: List<AppImageEntity>) {
        startAnalysis(images)
    }

    fun exportToEquityTracker(
        record: ReceiptScannerRecord,
        onExported: (Long) -> Unit = {}
    ) {
        val exporter = bookkeepingService ?: return
        if (_isExporting.value) return
        _isExporting.value = true
        vmScope.launch {
            try {
                val result = exporter.exportReceipt(record)
                BookkeepingNotificationReporter.report(result)
                if (result is BookkeepingExportResult.Success) {
                    val updated = record.copy(exportedAt = result.exportedAt)
                    if (uiState.value.record.id == record.id) {
                        updateRecord(updated)
                    }
                    onExported(result.exportedAt)
                }
            } finally {
                _isExporting.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LensWiseApplication
                val settingsRepo = SettingsPreferencesRepository(app)
                val service = ReceiptScannerService(app, app.receiptHistoryRepository, app.locationService)
                ReceiptScannerViewModel(
                    agentFactory = {
                        val provider = AiProviderFactory.createProviderForAgent(
                            agentType = com.lenswise.app.features.ai.domain.AiAgentType.RECEIPT_SCANNER,
                            configRepo = app.aiConfigRepository
                        )
                        val targetLang = settingsRepo.getTargetLanguage()
                        ReceiptScannerAgent(
                            provider = provider,
                            logger = app.apiLogManager,
                            targetLanguage = targetLang
                        )
                    },
                    service = service,
                    bookkeepingService = app.receiptBookkeepingService,
                    chatAgentFactory = {
                        val provider = AiProviderFactory.createProviderForAgent(
                            agentType = com.lenswise.app.features.ai.domain.AiAgentType.AI_CHAT,
                            configRepo = app.aiConfigRepository
                        )
                        UniversalChatAgent(
                            provider = provider,
                            logger = app.apiLogManager,
                            defaultSystemPrompt = "你是一個頂級消費與發票分析顧問 AI，請根據提供的發票內容，簡潔、專業、精確地回答問題。"
                        )
                    },
                    capturedImageRepository = app.capturedImageRepository
                )
            }
        }
    }
}
