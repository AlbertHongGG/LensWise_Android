package com.lenswise.app.features.settings

import com.lenswise.app.core.storage.SettingsPreferencesDataSource
import com.lenswise.app.domain.model.settings.TargetLanguage
import com.lenswise.app.features.settings.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {

    private class FakeSettingsPreferencesDataSource(
        private var dark: Boolean = true,
        private var notif: Boolean = true,
        private var api: Boolean = true,
        private var lang: TargetLanguage = TargetLanguage.TRADITIONAL_CHINESE,
        private var locationTagging: Boolean = false
    ) : SettingsPreferencesDataSource {
        override fun isDarkMode(): Boolean = dark
        override fun setDarkMode(enabled: Boolean) { dark = enabled }
        override fun isNotificationLogEnabled(): Boolean = notif
        override fun setNotificationLogEnabled(enabled: Boolean) { notif = enabled }
        override fun isApiLogEnabled(): Boolean = api
        override fun setApiLogEnabled(enabled: Boolean) { api = enabled }
        override fun getTargetLanguage(): TargetLanguage = lang
        override fun setTargetLanguage(language: TargetLanguage) { lang = language }
        override fun isLocationTaggingEnabled(): Boolean = locationTagging
        override fun setLocationTaggingEnabled(enabled: Boolean) { locationTagging = enabled }
    }

    private class FakeAiConfigRepository(
        initialEnabled: Boolean = true
    ) : com.lenswise.app.features.ai.config.IAiConfigRepository {
        private val _state = kotlinx.coroutines.flow.MutableStateFlow(
            com.lenswise.app.features.ai.config.AiConfigState(isAiAgentEnabled = initialEnabled)
        )
        override val configState: kotlinx.coroutines.flow.StateFlow<com.lenswise.app.features.ai.config.AiConfigState> = _state
        override fun getEffectiveConfigFor(agentType: com.lenswise.app.features.ai.domain.AiAgentType) =
            _state.value.getEffectiveConfigFor(agentType)
        override fun setAiAgentEnabled(enabled: Boolean) {
            _state.value = _state.value.copy(isAiAgentEnabled = enabled)
        }
        override fun selectGlobalProvider(type: com.lenswise.app.features.ai.config.AiProviderType) {
            _state.value = _state.value.copy(selectedGlobalProvider = type)
        }
        override fun saveGlobalProviderConfig(
            type: com.lenswise.app.features.ai.config.AiProviderType,
            config: com.lenswise.app.features.ai.config.AiProviderConfig
        ) {
            val updated = _state.value.globalProviderConfigs.toMutableMap()
            updated[type] = config
            _state.value = _state.value.copy(globalProviderConfigs = updated)
        }
        override fun saveAgentProvider(
            agentType: com.lenswise.app.features.ai.domain.AiAgentType,
            providerType: com.lenswise.app.features.ai.config.AiProviderType
        ) {
            val current = _state.value.getAgentConfig(agentType)
            val updatedAgents = _state.value.agentConfigs.toMutableMap()
            updatedAgents[agentType] = current.copy(providerType = providerType)
            _state.value = _state.value.copy(agentConfigs = updatedAgents)
        }
        override fun saveAgentFieldConfig(
            agentType: com.lenswise.app.features.ai.domain.AiAgentType,
            providerType: com.lenswise.app.features.ai.config.AiProviderType,
            config: com.lenswise.app.features.ai.config.AiProviderConfig
        ) {
            val current = _state.value.getAgentConfig(agentType)
            val localConfigs = current.providerConfigs.toMutableMap()
            localConfigs[providerType] = config
            val updatedAgents = _state.value.agentConfigs.toMutableMap()
            updatedAgents[agentType] = current.copy(providerConfigs = localConfigs)
            _state.value = _state.value.copy(agentConfigs = updatedAgents)
        }
        override fun saveAgentConfig(
            agentType: com.lenswise.app.features.ai.domain.AiAgentType,
            providerType: com.lenswise.app.features.ai.config.AiProviderType?,
            config: com.lenswise.app.features.ai.config.AiProviderConfig?
        ) {
            if (providerType != null) {
                saveAgentProvider(agentType, providerType)
            }
            if (config != null) {
                val targetProvider = providerType ?: _state.value.getAgentConfig(agentType).providerType
                saveAgentFieldConfig(agentType, targetProvider, config)
            }
        }
    }

    @Test
    fun testSettingsInitialStateRestoration() {
        val fakeSource = FakeSettingsPreferencesDataSource(
            dark = false,
            notif = true,
            api = false,
            lang = TargetLanguage.ENGLISH
        )
        val fakeAiRepo = FakeAiConfigRepository(initialEnabled = false)
        val viewModel = SettingsViewModel(fakeSource, fakeAiRepo)

        assertFalse(viewModel.uiState.value.isDarkMode)
        assertTrue(viewModel.uiState.value.isNotificationLogEnabled)
        assertFalse(viewModel.uiState.value.isApiLogEnabled)
        assertFalse(viewModel.uiState.value.isAiAgentEnabled)
        assertEquals(TargetLanguage.ENGLISH, viewModel.uiState.value.targetLanguage)
        assertEquals("English", viewModel.uiState.value.targetLanguage.displayName)
    }

    @Test
    fun testSettingsToggleUpdatesStateAndPersistence() {
        val fakeSource = FakeSettingsPreferencesDataSource()
        val fakeAiRepo = FakeAiConfigRepository(initialEnabled = true)
        val testScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        val viewModel = SettingsViewModel(fakeSource, fakeAiRepo, testScope)

        viewModel.setDarkMode(false)
        assertFalse(viewModel.uiState.value.isDarkMode)
        assertFalse(fakeSource.isDarkMode())

        viewModel.setNotificationLogEnabled(false)
        assertFalse(viewModel.uiState.value.isNotificationLogEnabled)
        assertFalse(fakeSource.isNotificationLogEnabled())

        viewModel.setApiLogEnabled(false)
        assertFalse(viewModel.uiState.value.isApiLogEnabled)
        assertFalse(fakeSource.isApiLogEnabled())

        viewModel.setAiAgentEnabled(false)
        assertFalse(viewModel.uiState.value.isAiAgentEnabled)
        assertFalse(fakeAiRepo.configState.value.isAiAgentEnabled)

        viewModel.setAiAgentEnabled(true)
        assertTrue(viewModel.uiState.value.isAiAgentEnabled)
        assertTrue(fakeAiRepo.configState.value.isAiAgentEnabled)

        viewModel.setTargetLanguage(TargetLanguage.JAPANESE)
        assertEquals(TargetLanguage.JAPANESE, viewModel.uiState.value.targetLanguage)
        assertEquals("日本語", viewModel.uiState.value.targetLanguage.displayName)
        assertEquals(TargetLanguage.JAPANESE, fakeSource.getTargetLanguage())

        viewModel.setTargetLanguage(TargetLanguage.KOREAN)
        assertEquals(TargetLanguage.KOREAN, viewModel.uiState.value.targetLanguage)
        assertEquals("한국어", viewModel.uiState.value.targetLanguage.displayName)
        assertEquals(TargetLanguage.KOREAN, fakeSource.getTargetLanguage())
    }

    @Test
    fun testDefaultBackupFileName_matchesExpectedPattern() {
        val fakeSource = FakeSettingsPreferencesDataSource()
        val fakeAiRepo = FakeAiConfigRepository()
        val viewModel = SettingsViewModel(fakeSource, fakeAiRepo)

        val fileName = viewModel.getDefaultBackupFileName()
        assertTrue(fileName.startsWith("LensWise_Backup_"))
        assertTrue(fileName.endsWith(".zip"))
    }

    @Test
    fun testBackupOperationState_initialStateIsIdleAndMutuallyExclusive() {
        val fakeSource = FakeSettingsPreferencesDataSource()
        val fakeAiRepo = FakeAiConfigRepository()
        val viewModel = SettingsViewModel(fakeSource, fakeAiRepo)

        assertEquals(BackupOperationState.Idle, viewModel.uiState.value.backupState)
        assertFalse(viewModel.uiState.value.backupState.isInProgress)
        assertFalse(viewModel.uiState.value.backupState.isExporting)
        assertFalse(viewModel.uiState.value.backupState.isImporting)

        // Verify state properties are strictly mutually exclusive
        val exporting = BackupOperationState.Exporting
        assertTrue(exporting.isInProgress)
        assertTrue(exporting.isExporting)
        assertFalse(exporting.isImporting)

        val importing = BackupOperationState.Importing
        assertTrue(importing.isInProgress)
        assertFalse(importing.isExporting)
        assertTrue(importing.isImporting)
    }
}

