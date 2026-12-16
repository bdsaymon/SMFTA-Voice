package com.saymon.smftavoice

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.R
import com.saymon.smftavoice.ui.theme.SmftaBgDark
import com.saymon.smftavoice.ui.theme.SmftaBorderSubtle
import com.saymon.smftavoice.ui.theme.SmftaCream
import com.saymon.smftavoice.ui.theme.SmftaDanger
import com.saymon.smftavoice.ui.theme.SmftaMutedText
import com.saymon.smftavoice.ui.theme.SmftaSuccess
import com.saymon.smftavoice.ui.theme.SmftaSurfaceDark
import com.saymon.smftavoice.ui.theme.SmftaSurfaceElevated
import com.saymon.smftavoice.ui.theme.SmftaTerracotta
import com.saymon.smftavoice.ui.theme.SmftaTerracottaSoft
import com.saymon.smftavoice.ui.theme.SmftaVoiceTheme
import com.saymon.smftavoice.ui.theme.SmftaWarning
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrbState(val labelBn: String) {
    IDLE("প্রস্তুত"),
    LISTENING("শুনছি…"),
    THINKING("ভাবছি…"),
    SPEAKING("বলছি…")
}

enum class MainTab(val routeId: String, val label: String) {
    VOICE("voice", "Voice"),
    PERMISSIONS("permissions", "Permissions"),
    SETTINGS("settings", "Settings")
}

data class PermissionSnapshot(
    val micGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false
)

data class MainUiState(
    val activeTab: MainTab = MainTab.VOICE,
    val orbState: OrbState = OrbState.IDLE,
    val liveTranscript: String = "",
    val speechStatusNote: String = "",
    val ttsStatusNote: String = "",
    val rmsNormalized: Float = 0f,
    val settings: AppSettings = AppSettings(),
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val chatMessages: List<ChatMessage> = emptyList(),
    val streamingAssistantText: String = "",
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val showAccessibilityHint: Boolean = false,
    val agentModeEnabled: Boolean = false,
    val memories: List<MemoryItem> = emptyList(),
    val licenseStatus: LicenseStatus = LicenseStatus(),
    val actionLogs: List<String> = emptyList(),
    val pendingVisionConsentQuestion: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = Prefs(appContext)
    private val deviceActions = DeviceActions(appContext)
    private val aiClient = AiClient()
    private val memoryStore = MemoryStore(appContext)
    private val licenseManager = LicenseManager(appContext)
    private val agentExecutor = AgentExecutor(
        runner = AndroidAgentActionRunner(deviceActions),
        logCallback = { action, ok, detail -> prefs.appendActionLog(action, ok, detail) }
    )

    private val _uiState = MutableStateFlow(
        MainUiState(
            settings = prefs.loadSettings(),
            hasApiKey = prefs.hasApiKey(),
            maskedApiKey = prefs.getMaskedApiKey(),
            chatMessages = prefs.loadChatHistory(),
            memories = memoryStore.loadAll(),
            licenseStatus = licenseManager.getStatus(),
            actionLogs = prefs.loadActionLogs()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val hudRunning: StateFlow<Boolean> = FloatingHudService.isRunning
    val wakeWordStats: StateFlow<WakeWordStats> = WakeWordService.stats
    val wakeModelDownloadState: StateFlow<WakeModelDownloadState> = VoskModelManager.downloadState
    val agentState: StateFlow<AgentExecutionState> = agentExecutor.state

    private var activeAiJob: Job? = null
    private var activeAgentJob: Job? = null
    private var modelDownloadJob: Job? = null
    private var pendingVisionQuestion: String = ""

    private val voiceController = VoiceController(
        context = appContext,
        callbacks = object : VoiceCallbacks {
            override fun onListeningStarted() {
                _uiState.update {
                    it.copy(
                        orbState = OrbState.LISTENING,
                        liveTranscript = "",
                        speechStatusNote = ""
                    )
                }
            }

            override fun onPartialTranscript(text: String) {
                _uiState.update { it.copy(liveTranscript = text) }
            }

            override fun onFinalTranscript(text: String) {
                WakeWordService.resumeAfterStt(appContext)
                _uiState.update { it.copy(liveTranscript = text, rmsNormalized = 0f) }
                handleUserInput(text)
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _uiState.update { it.copy(rmsNormalized = normalized) }
            }

            override fun onSpeechError(messageBn: String) {
                WakeWordService.resumeAfterStt(appContext)
                _uiState.update {
                    it.copy(
                        orbState = OrbState.IDLE,
                        rmsNormalized = 0f,
                        speechStatusNote = messageBn
                    )
                }
            }

            override fun onSpeakingStateChanged(speaking: Boolean) {
                _uiState.update { current ->
                    val nextOrb = when {
                        speaking -> OrbState.SPEAKING
                        current.orbState == OrbState.SPEAKING -> OrbState.IDLE
                        else -> current.orbState
                    }
                    current.copy(orbState = nextOrb)
                }
            }

            override fun onTtsStatusChanged(ready: Boolean, detailBn: String) {
                _uiState.update { it.copy(ttsStatusNote = detailBn) }
            }
        }
    )

    init {
        val current = _uiState.value.settings
        voiceController.updateTtsConfig(current.ttsEnabled, current.ttsVoiceGender)
        VoskModelManager.refreshState(appContext)
        refreshPermissions()
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == MainTab.PERMISSIONS) refreshPermissions()
        if (tab == MainTab.SETTINGS) {
            VoskModelManager.refreshState(appContext)
            _uiState.update {
                it.copy(
                    memories = memoryStore.loadAll(),
                    licenseStatus = licenseManager.getStatus(),
                    actionLogs = prefs.loadActionLogs()
                )
            }
        }
    }

    fun refreshPermissions() {
        val mic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val overlay = Settings.canDrawOverlays(appContext)
        val accessibility = VoiceAccessibilityService.isServiceEnabled(appContext)

        _uiState.update {
            it.copy(
                permissions = PermissionSnapshot(
                    micGranted = mic,
                    notificationsGranted = notif,
                    overlayGranted = overlay,
                    accessibilityEnabled = accessibility
                ),
                licenseStatus = licenseManager.getStatus()
            )
        }
    }

    fun startListening() {
        if (!ensureLicensed()) return
        refreshPermissions()
        if (!_uiState.value.permissions.micGranted) {
            _uiState.update {
                it.copy(
                    orbState = OrbState.IDLE,
                    speechStatusNote = "Microphone permission দেওয়া নেই। Permissions tab থেকে চালু করুন।"
                )
            }
            return
        }
        stopActiveJobsAndSpeech()
        WakeWordService.pauseForStt(appContext)
        _uiState.update {
            it.copy(
                activeTab = MainTab.VOICE,
                orbState = OrbState.LISTENING,
                liveTranscript = "",
                speechStatusNote = ""
            )
        }
        voiceController.startListening(_uiState.value.settings.language)
    }

    fun stopAll() {
        stopActiveJobsAndSpeech()
        agentExecutor.stop()
        WakeWordService.resumeAfterStt(appContext)
        _uiState.update {
            it.copy(
                orbState = OrbState.IDLE,
                rmsNormalized = 0f,
                streamingAssistantText = ""
            )
        }
    }

    private fun stopActiveJobsAndSpeech() {
        activeAiJob?.cancel()
        activeAiJob = null
        voiceController.stopAll()
    }

    fun toggleLanguageQuick() {
        val current = _uiState.value.settings
        val nextLang = if (current.language == "bn-BD") "en-US" else "bn-BD"
        val updated = current.copy(language = nextLang)
        prefs.setLanguage(nextLang)
        _uiState.update { it.copy(settings = updated) }
    }

    fun toggleAgentMode() {
        _uiState.update { it.copy(agentModeEnabled = !it.agentModeEnabled) }
    }

    fun handleUserInput(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        // If Multi-Step Agent is awaiting voice/text confirmation ("হ্যাঁ" / "বাতিল")
        if (agentExecutor.state.value.pendingConfirmStep != null) {
            val approved = AgentExecutor.isVoiceConfirmationApproved(text)
            agentExecutor.confirmPendingStep(approved)
            appendMessage(ChatMessage(role = ChatRole.USER, text = text))
            return
        }

        if (!ensureLicensed()) return

        stopActiveJobsAndSpeech()
        appendMessage(ChatMessage(role = ChatRole.USER, text = text))
        _uiState.update { it.copy(liveTranscript = text, speechStatusNote = "", showAccessibilityHint = false) }

        // Always enforce Safety Block List first — even in Agent Mode
        val parsed = CommandParser.parse(text)
        if (parsed is ParsedCommand.SafetyBlocked) {
            prefs.appendActionLog("SAFETY_BLOCK:${parsed.category.name}", false, parsed.reasonBn)
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_BLOCK, text = parsed.reasonBn))
            _uiState.update { it.copy(orbState = OrbState.IDLE) }
            voiceController.speak(parsed.reasonBn, flush = true)
            return
        }

        // Phase 3 Multi-Step Agent mode when toggled on by user
        if (_uiState.value.agentModeEnabled && parsed is ParsedCommand.AiChat) {
            runMultiStepAgent(text)
            return
        }

        when (parsed) {
            is ParsedCommand.SafetyBlocked -> Unit
            is ParsedCommand.OpenApp -> executeLocal("OPEN_APP", deviceActions.openApp(parsed.appQuery))
            is ParsedCommand.YouTubeSearch -> executeLocal("YOUTUBE", deviceActions.youtubeSearch(parsed.query))
            is ParsedCommand.WebSearch -> executeLocal("WEB_SEARCH", deviceActions.webSearch(parsed.query))
            is ParsedCommand.Flashlight -> executeLocal("FLASHLIGHT", deviceActions.setFlashlight(parsed.turnOn))
            is ParsedCommand.Volume -> executeLocal("VOLUME", deviceActions.adjustVolume(parsed.action))
            is ParsedCommand.SetAlarm -> executeLocal("ALARM", deviceActions.setAlarm(parsed.hour24, parsed.minute, parsed.label))
            is ParsedCommand.SetTimer -> executeLocal("TIMER", deviceActions.setTimer(parsed.seconds, parsed.label))
            is ParsedCommand.DialNumber -> executeLocal("DIAL", deviceActions.dialNumber(parsed.phoneNumber))
            ParsedCommand.OpenWifiSettings -> executeLocal("WIFI_SETTINGS", deviceActions.openWifiSettings())
            ParsedCommand.OpenBluetoothSettings -> executeLocal("BT_SETTINGS", deviceActions.openBluetoothSettings())
            ParsedCommand.TellTime -> executeLocal("TIME", deviceActions.getCurrentTime(_uiState.value.settings.language))
            ParsedCommand.TellDate -> executeLocal("DATE", deviceActions.getCurrentDate(_uiState.value.settings.language))

            ParsedCommand.TellJoke -> {
                if (prefs.hasApiKey()) {
                    runAiChat(text)
                } else {
                    executeLocal("LOCAL_JOKE", deviceActions.getLocalJoke(_uiState.value.settings.language))
                }
            }

            ParsedCommand.AccessBack -> executeAccessibility("BACK") { it.performBack() }
            ParsedCommand.AccessHome -> executeAccessibility("HOME") { it.performHome() }
            ParsedCommand.AccessRecents -> executeAccessibility("RECENTS") { it.performRecents() }
            ParsedCommand.AccessNotifications -> executeAccessibility("NOTIFICATIONS") { it.performNotifications() }
            is ParsedCommand.AccessClickText -> executeAccessibility("CLICK_TEXT") { it.clickByText(parsed.targetText) }
            is ParsedCommand.AccessTypeText -> executeAccessibility("TYPE_TEXT") { it.typeText(parsed.textToType) }
            is ParsedCommand.AccessScroll -> executeAccessibility("SCROLL") { it.scroll(parsed.down) }

            is ParsedCommand.ScreenVision -> {
                val err = prepareScreenVision(parsed.question)
                if (err == null) {
                    _uiState.update { it.copy(pendingVisionConsentQuestion = parsed.question, orbState = OrbState.IDLE) }
                } else {
                    _uiState.update { it.copy(orbState = OrbState.IDLE) }
                }
            }

            is ParsedCommand.SaveMemory -> {
                val res = memoryStore.add(MemoryCategory.NOTE, "Voice Memory", parsed.fact)
                val msg = if (res.isSuccess) {
                    _uiState.update { it.copy(memories = memoryStore.loadAll()) }
                    "মনে রেখেছি: \"${parsed.fact}\""
                } else {
                    res.exceptionOrNull()?.message ?: "এটি memory-তে সংরক্ষণ করা যাবে না।"
                }
                val role = if (res.isSuccess) ChatRole.ASSISTANT else ChatRole.SYSTEM_BLOCK
                prefs.appendActionLog("MEMORY_VOICE_ADD", res.isSuccess, msg)
                appendMessage(ChatMessage(role = role, text = msg))
                _uiState.update { it.copy(orbState = OrbState.IDLE) }
                voiceController.speak(msg, flush = true)
            }

            is ParsedCommand.AiChat -> runAiChat(parsed.prompt)
        }
    }

    fun consumePendingVisionConsent() {
        _uiState.update { it.copy(pendingVisionConsentQuestion = null) }
    }

    fun refreshActionLogs() {
        _uiState.update { it.copy(actionLogs = prefs.loadActionLogs()) }
    }

    fun clearActionLogs() {
        prefs.clearActionLogs()
        _uiState.update { it.copy(actionLogs = emptyList()) }
    }

    // --- Phase 3: Screen Vision ---

    fun prepareScreenVision(question: String): String? {
        if (!ensureLicensed()) return _uiState.value.licenseStatus.statusMessageBn
        if (!prefs.hasApiKey()) {
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = AiClient.MSG_NO_KEY))
            return AiClient.MSG_NO_KEY
        }
        val settings = _uiState.value.settings
        val visionValidation = ScreenVisionManager.validateVisionConfig(settings.baseUrl, settings.visionModel)
        if (visionValidation != null) {
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = visionValidation))
            voiceController.speak(visionValidation, flush = true)
            return visionValidation
        }
        pendingVisionQuestion = question.trim().ifBlank { "এই স্ক্রিনে কী দেখা যাচ্ছে তা সংক্ষেপে বাংলায় বলো।" }
        return null
    }

    fun onScreenVisionConsentResult(resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data == null) {
            val msg = "Screen Vision অনুমতি বাতিল করা হয়েছে।"
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = msg))
            return
        }

        val apiKey = prefs.getApiKey()
        val settings = _uiState.value.settings
        val question = pendingVisionQuestion.ifBlank { "এই স্ক্রিনে কী দেখা যাচ্ছে তা সংক্ষেপে বাংলায় বলো।" }
        appendMessage(ChatMessage(role = ChatRole.USER, text = "[Screen Vision] $question"))
        _uiState.update { it.copy(orbState = OrbState.THINKING) }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val capture = ScreenVisionManager.captureSingleFrameBase64(appContext, resultCode, data)
            if (capture.isFailure) {
                val err = capture.exceptionOrNull()?.message ?: "স্ক্রিন ক্যাপচার করা যায়নি।"
                val role = if (capture.exceptionOrNull() is SecurityException) ChatRole.SYSTEM_BLOCK else ChatRole.SYSTEM_INFO
                appendMessage(ChatMessage(role = role, text = err))
                prefs.appendActionLog("SCREEN_VISION", false, err)
                _uiState.update { it.copy(orbState = OrbState.IDLE) }
                voiceController.speak(err, flush = true)
                return@launch
            }

            val base64 = capture.getOrThrow()
            val memoryCtx = memoryStore.buildPromptContext()
            when (val res = aiClient.analyzeScreenVision(settings, apiKey, base64, question, memoryCtx)) {
                is AiStreamResult.Success -> {
                    appendMessage(ChatMessage(role = ChatRole.ASSISTANT, text = res.fullText))
                    prefs.appendActionLog("SCREEN_VISION", true, "visionModel=${settings.visionModel}")
                    _uiState.update { it.copy(orbState = OrbState.IDLE) }
                    voiceController.speak(res.fullText, flush = true)
                }
                is AiStreamResult.Error -> {
                    appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = res.userMessageBn))
                    prefs.appendActionLog("SCREEN_VISION", false, "http=${res.httpCode ?: "err"}")
                    _uiState.update { it.copy(orbState = OrbState.IDLE) }
                    voiceController.speak(res.userMessageBn, flush = true)
                }
            }
        }
    }

    // --- Phase 3: Multi-Step Agent ---

    private fun runMultiStepAgent(goal: String) {
        val apiKey = prefs.getApiKey()
        if (apiKey.isBlank()) {
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = AiClient.MSG_NO_KEY))
            voiceController.speak(AiClient.MSG_NO_KEY, flush = true)
            return
        }

        val currentSettings = _uiState.value.settings
        _uiState.update { it.copy(orbState = OrbState.THINKING) }

        activeAgentJob?.cancel()
        activeAgentJob = viewModelScope.launch {
            val planResult = aiClient.requestAgentPlan(
                settings = currentSettings,
                apiKey = apiKey,
                userGoal = goal,
                memoryContext = memoryStore.buildPromptContext()
            )
            when (planResult) {
                is AiStreamResult.Error -> {
                    appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = planResult.userMessageBn))
                    _uiState.update { it.copy(orbState = OrbState.IDLE) }
                    voiceController.speak(planResult.userMessageBn, flush = true)
                }
                is AiStreamResult.Success -> {
                    val parsedSteps = AgentExecutor.parsePlanJson(planResult.fullText)
                    if (parsedSteps.isFailure) {
                        val err = parsedSteps.exceptionOrNull()?.message
                            ?: "Agent-এর JSON schema বৈধ নয় — কোনো action চালানো হয়নি।"
                        appendMessage(ChatMessage(role = ChatRole.SYSTEM_BLOCK, text = err))
                        prefs.appendActionLog("AGENT_SCHEMA_REJECT", false, err)
                        _uiState.update { it.copy(orbState = OrbState.IDLE) }
                        voiceController.speak(err, flush = true)
                        return@launch
                    }

                    val finalState = agentExecutor.executePlan(
                        goal = goal,
                        steps = parsedSteps.getOrThrow(),
                        onSpeak = { spoken -> voiceController.speak(spoken, flush = true) }
                    )
                    if (finalState.finalSummaryBn.isNotBlank()) {
                        appendMessage(ChatMessage(role = ChatRole.ASSISTANT, text = finalState.finalSummaryBn))
                    }
                    _uiState.update { it.copy(orbState = OrbState.IDLE) }
                }
            }
        }
    }

    fun confirmAgentStep(approved: Boolean) = agentExecutor.confirmPendingStep(approved)
    fun stopAgent() {
        agentExecutor.stop()
        activeAgentJob?.cancel()
        _uiState.update { it.copy(orbState = OrbState.IDLE) }
    }
    fun dismissAgentReport() = agentExecutor.reset()

    // --- Phase 2: Offline Wake Word ---

    fun downloadVoskModel() {
        if (modelDownloadJob?.isActive == true) return
        modelDownloadJob = viewModelScope.launch {
            VoskModelManager.downloadAndInstallModel(appContext)
        }
    }

    fun deleteVoskModel(): String {
        WakeWordService.stop(appContext)
        VoskModelManager.deleteModel(appContext)
        _uiState.update { it.copy(settings = it.settings.copy(wakeWordEnabled = false)) }
        return "Vosk অফলাইন মডেল মুছে ফেলা হয়েছে।"
    }

    fun toggleWakeWord(enable: Boolean): String {
        refreshPermissions()
        return if (enable) {
            if (!_uiState.value.permissions.micGranted) {
                "Wake Word চালু করতে আগে Permissions tab থেকে Microphone permission দিন।"
            } else if (!VoskModelManager.isModelReady(appContext)) {
                downloadVoskModel()
                "প্রথমে Vosk মডেল ডাউনলোড হচ্ছে। সম্পন্ন হলে আবার Wake Word চালু করুন।"
            } else {
                val started = WakeWordService.start(appContext)
                if (started) {
                    _uiState.update { it.copy(settings = it.settings.copy(wakeWordEnabled = true)) }
                    "অফলাইন “Hey SMFTA” Wake Word চালু হয়েছে।"
                } else {
                    "Wake Word চালু করা যায়নি।"
                }
            }
        } else {
            WakeWordService.stop(appContext)
            _uiState.update { it.copy(settings = it.settings.copy(wakeWordEnabled = false)) }
            "Wake Word বন্ধ করা হয়েছে।"
        }
    }

    fun markWakeFalseTrigger() {
        WakeWordService.markFalseTrigger(appContext)
        _uiState.update { it.copy(actionLogs = prefs.loadActionLogs()) }
    }

    // --- Phase 3: Local Memory CRUD ---

    fun addMemory(category: MemoryCategory, key: String, value: String): String? {
        val res = memoryStore.add(category, key, value)
        if (res.isSuccess) {
            _uiState.update { it.copy(memories = memoryStore.loadAll()) }
            return null
        }
        return res.exceptionOrNull()?.message ?: "Memory সংরক্ষণ করা যায়নি।"
    }

    fun updateMemory(id: String, category: MemoryCategory, key: String, value: String): String? {
        val res = memoryStore.update(id, category, key, value)
        if (res.isSuccess) {
            _uiState.update { it.copy(memories = memoryStore.loadAll()) }
            return null
        }
        return res.exceptionOrNull()?.message ?: "Memory আপডেট করা যায়নি।"
    }

    fun deleteMemory(id: String) {
        memoryStore.delete(id)
        _uiState.update { it.copy(memories = memoryStore.loadAll()) }
    }

    // --- Phase 4: Licensing ---

    fun setLicenseMode(mode: LicenseMode) {
        val updated = licenseManager.setMode(mode)
        _uiState.update { it.copy(licenseStatus = updated) }
    }

    fun activateLicenseKey(rawKey: String): String? {
        val res = licenseManager.activateKey(rawKey)
        _uiState.update { it.copy(licenseStatus = licenseManager.getStatus()) }
        return res.exceptionOrNull()?.message
    }

    fun deactivateLicenseKey() {
        val updated = licenseManager.deactivateKey()
        _uiState.update { it.copy(licenseStatus = updated) }
    }

    private fun ensureLicensed(): Boolean {
        val status = licenseManager.getStatus()
        _uiState.update { it.copy(licenseStatus = status) }
        if (!status.isLicensed) {
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = status.statusMessageBn))
            return false
        }
        return true
    }

    // --- Phase 1 Core Execution ---

    private fun executeLocal(actionTag: String, result: ActionResult) {
        prefs.appendActionLog(actionTag, result.success, result.messageBn)
        appendMessage(ChatMessage(role = ChatRole.ASSISTANT, text = result.messageBn))
        _uiState.update { it.copy(orbState = OrbState.IDLE) }
        voiceController.speak(result.messageBn, flush = true)
    }

    private fun executeAccessibility(
        actionTag: String,
        block: (VoiceAccessibilityService) -> ActionResult
    ) {
        val service = VoiceAccessibilityService.instance
        val result = if (service == null) {
            VoiceAccessibilityService.disabledMessage()
        } else {
            block(service)
        }
        prefs.appendActionLog("ACCESS_$actionTag", result.success, result.messageBn)
        appendMessage(
            ChatMessage(
                role = if (result.needsAccessibilitySettings) ChatRole.SYSTEM_INFO else ChatRole.ASSISTANT,
                text = result.messageBn
            )
        )
        _uiState.update {
            it.copy(
                orbState = OrbState.IDLE,
                showAccessibilityHint = result.needsAccessibilitySettings
            )
        }
        voiceController.speak(result.messageBn, flush = true)
    }

    private fun runAiChat(prompt: String) {
        val apiKey = prefs.getApiKey()
        if (apiKey.isBlank()) {
            appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = AiClient.MSG_NO_KEY))
            _uiState.update { it.copy(orbState = OrbState.IDLE) }
            voiceController.speak(AiClient.MSG_NO_KEY, flush = true)
            return
        }

        val currentSettings = _uiState.value.settings
        val historySnapshot = _uiState.value.chatMessages
        val memoryCtx = memoryStore.buildPromptContext()

        _uiState.update {
            it.copy(
                orbState = OrbState.THINKING,
                streamingAssistantText = ""
            )
        }

        activeAiJob = viewModelScope.launch {
            val streamed = StringBuilder()
            var firstSentenceSpoken = false

            val result = aiClient.streamChat(
                settings = currentSettings,
                apiKey = apiKey,
                recentHistory = historySnapshot,
                userPrompt = prompt,
                memoryContext = memoryCtx,
                onToken = { token ->
                    streamed.append(token)
                    _uiState.update { it.copy(streamingAssistantText = streamed.toString()) }
                },
                onSentence = { sentence ->
                    val flush = !firstSentenceSpoken
                    firstSentenceSpoken = true
                    voiceController.speak(sentence, flush = flush)
                }
            )

            when (result) {
                is AiStreamResult.Success -> {
                    appendMessage(ChatMessage(role = ChatRole.ASSISTANT, text = result.fullText))
                    prefs.appendActionLog("AI_CHAT", true, "model=${currentSettings.model}")
                    _uiState.update { current ->
                        current.copy(
                            streamingAssistantText = "",
                            orbState = if (current.orbState == OrbState.SPEAKING) OrbState.SPEAKING else OrbState.IDLE
                        )
                    }
                }

                is AiStreamResult.Error -> {
                    appendMessage(ChatMessage(role = ChatRole.SYSTEM_INFO, text = result.userMessageBn))
                    prefs.appendActionLog("AI_CHAT", false, "http=${result.httpCode ?: "net"}")
                    _uiState.update {
                        it.copy(
                            streamingAssistantText = "",
                            orbState = OrbState.IDLE
                        )
                    }
                    voiceController.speak(result.userMessageBn, flush = true)
                }
            }
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        prefs.saveSettings(newSettings)
        voiceController.updateTtsConfig(newSettings.ttsEnabled, newSettings.ttsVoiceGender)
        _uiState.update { it.copy(settings = newSettings) }
    }

    fun saveApiKey(rawKey: String): Result<Unit> {
        val result = prefs.saveApiKey(rawKey)
        _uiState.update {
            it.copy(
                hasApiKey = prefs.hasApiKey(),
                maskedApiKey = prefs.getMaskedApiKey()
            )
        }
        return result
    }

    fun clearApiKey() {
        prefs.clearApiKey()
        _uiState.update {
            it.copy(hasApiKey = false, maskedApiKey = "")
        }
    }

    fun toggleFloatingHud(enable: Boolean): String {
        refreshPermissions()
        return if (enable) {
            if (!_uiState.value.permissions.overlayGranted) {
                "Floating HUD চালু করতে আগে Permissions tab থেকে Overlay permission দিন।"
            } else {
                val started = FloatingHudService.start(appContext)
                if (started) {
                    _uiState.update { it.copy(settings = it.settings.copy(floatingHudEnabled = true)) }
                    "Floating HUD চালু হয়েছে।"
                } else {
                    "Floating HUD চালু করা যায়নি।"
                }
            }
        } else {
            FloatingHudService.stop(appContext)
            _uiState.update { it.copy(settings = it.settings.copy(floatingHudEnabled = false)) }
            "Floating HUD বন্ধ করা হয়েছে।"
        }
    }

    fun clearChatHistory() {
        prefs.clearChatHistory()
        _uiState.update { it.copy(chatMessages = emptyList(), liveTranscript = "") }
    }

    fun exportChatHistoryText(): String = prefs.exportChatHistoryText()

    private fun appendMessage(msg: ChatMessage) {
        val updated = _uiState.value.chatMessages + msg
        prefs.saveChatHistory(updated)
        _uiState.update { it.copy(chatMessages = updated) }
    }

    override fun onCleared() {
        activeAiJob?.cancel()
        activeAgentJob?.cancel()
        modelDownloadJob?.cancel()
        agentExecutor.stop()
        voiceController.release()
        super.onCleared()
    }
}

class MainActivity : ComponentActivity() {

    private var pendingAutoListen = mutableStateOf(false)
    private var pendingFromWakeWord = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        checkAutoListenIntent(intent)

        setContent {
            SmftaVoiceTheme {
                val vm: MainViewModel = viewModel()
                val autoListen by pendingAutoListen
                val fromWake by pendingFromWakeWord
                LaunchedEffect(autoListen) {
                    if (autoListen) {
                        val shouldDelay = fromWake
                        pendingAutoListen.value = false
                        pendingFromWakeWord.value = false
                        if (shouldDelay) delay(180L)
                        vm.startListening()
                    }
                }
                SmftaVoiceRoot(viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkAutoListenIntent(intent)
    }

    private fun checkAutoListenIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(FloatingHudService.EXTRA_AUTO_LISTEN, false) == true) {
            pendingFromWakeWord.value =
                intent.getBooleanExtra(WakeWordService.EXTRA_TRIGGERED_BY_WAKE_WORD, false)
            intent.removeExtra(FloatingHudService.EXTRA_AUTO_LISTEN)
            intent.removeExtra(WakeWordService.EXTRA_TRIGGERED_BY_WAKE_WORD)
            pendingAutoListen.value = true
        }
    }
}

@Composable
private fun SmftaVoiceRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hudRunning by viewModel.hudRunning.collectAsStateWithLifecycle()
    val wakeStats by viewModel.wakeWordStats.collectAsStateWithLifecycle()
    val wakeModelState by viewModel.wakeModelDownloadState.collectAsStateWithLifecycle()
    val agentState by viewModel.agentState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.startListening()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Mic permission না দিলে voice input চলবে না; লিখে command দিতে পারবেন।")
            }
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val visionConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onScreenVisionConsentResult(result.resultCode, result.data)
    }

    LaunchedEffect(state.pendingVisionConsentQuestion) {
        if (state.pendingVisionConsentQuestion != null) {
            viewModel.consumePendingVisionConsent()
            visionConsentLauncher.launch(ScreenVisionManager.createConsentIntent(context))
        }
    }

    BackHandler(enabled = state.activeTab != MainTab.VOICE) {
        viewModel.selectTab(MainTab.VOICE)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SmftaBgDark)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = SmftaBgDark,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = SmftaSurfaceDark,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("nav_tab_${tab.routeId}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SmftaBgDark,
                                    selectedTextColor = SmftaTerracotta,
                                    indicatorColor = SmftaTerracotta,
                                    unselectedIconColor = SmftaMutedText,
                                    unselectedTextColor = SmftaMutedText
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SmftaSurfaceDark,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("rail_tab_${tab.routeId}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SmftaBgDark,
                                    selectedTextColor = SmftaTerracotta,
                                    indicatorColor = SmftaTerracotta,
                                    unselectedIconColor = SmftaMutedText,
                                    unselectedTextColor = SmftaMutedText
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        when (state.activeTab) {
                            MainTab.VOICE -> VoiceScreen(
                                state = state,
                                hudRunning = hudRunning,
                                wakeRunning = wakeStats.isRunning,
                                agentState = agentState,
                                onToggleListen = {
                                    if (state.orbState == OrbState.IDLE) {
                                        if (state.permissions.micGranted) {
                                            viewModel.startListening()
                                        } else {
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    } else {
                                        viewModel.stopAll()
                                    }
                                },
                                onSendText = { viewModel.handleUserInput(it) },
                                onToggleLanguage = { viewModel.toggleLanguageQuick() },
                                onToggleAgentMode = { viewModel.toggleAgentMode() },
                                onTriggerScreenVision = { question ->
                                    val error = viewModel.prepareScreenVision(question)
                                    if (error != null) {
                                        scope.launch { snackbarHostState.showSnackbar(error) }
                                    } else {
                                        visionConsentLauncher.launch(ScreenVisionManager.createConsentIntent(context))
                                    }
                                },
                                onConfirmAgentStep = { viewModel.confirmAgentStep(it) },
                                onStopAgent = { viewModel.stopAgent() },
                                onDismissAgent = { viewModel.dismissAgentReport() },
                                onOpenSettings = { viewModel.selectTab(MainTab.SETTINGS) },
                                onOpenPermissions = { viewModel.selectTab(MainTab.PERMISSIONS) }
                            )

                            MainTab.PERMISSIONS -> PermissionsScreen(
                                permissions = state.permissions,
                                onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onRequestNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onRefresh = { viewModel.refreshPermissions() }
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                state = state,
                                hudRunning = hudRunning,
                                wakeStats = wakeStats,
                                wakeModelState = wakeModelState,
                                onSaveSettings = { updated ->
                                    viewModel.updateSettings(updated)
                                    scope.launch { snackbarHostState.showSnackbar("Settings সংরক্ষিত হয়েছে।") }
                                },
                                onSaveApiKey = { rawKey ->
                                    val res = viewModel.saveApiKey(rawKey)
                                    scope.launch {
                                        if (res.isSuccess) {
                                            snackbarHostState.showSnackbar("API key Keystore-এ encrypted হয়ে সংরক্ষিত হয়েছে।")
                                        } else {
                                            snackbarHostState.showSnackbar("API key encrypt করা যায়নি। আবার চেষ্টা করুন।")
                                        }
                                    }
                                },
                                onClearApiKey = {
                                    viewModel.clearApiKey()
                                    scope.launch { snackbarHostState.showSnackbar("API key মুছে ফেলা হয়েছে।") }
                                },
                                onToggleHud = { enable ->
                                    val msg = viewModel.toggleFloatingHud(enable)
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onDownloadWakeModel = { viewModel.downloadVoskModel() },
                                onDeleteWakeModel = {
                                    val msg = viewModel.deleteVoskModel()
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onToggleWakeWord = { enable ->
                                    val msg = viewModel.toggleWakeWord(enable)
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onMarkWakeFalseTrigger = {
                                    viewModel.markWakeFalseTrigger()
                                    scope.launch { snackbarHostState.showSnackbar("False trigger রিপোর্ট যোগ হয়েছে।") }
                                },
                                onAddMemory = { cat, k, v -> viewModel.addMemory(cat, k, v) },
                                onUpdateMemory = { id, cat, k, v -> viewModel.updateMemory(id, cat, k, v) },
                                onDeleteMemory = { id ->
                                    viewModel.deleteMemory(id)
                                    scope.launch { snackbarHostState.showSnackbar("Memory মুছে ফেলা হয়েছে।") }
                                },
                                onSelectLicenseMode = { viewModel.setLicenseMode(it) },
                                onActivateLicenseKey = { viewModel.activateLicenseKey(it) },
                                onDeactivateLicenseKey = { viewModel.deactivateLicenseKey() },
                                onRefreshLogs = { viewModel.refreshActionLogs() },
                                onClearLogs = { viewModel.clearActionLogs() },
                                onClearHistory = {
                                    viewModel.clearChatHistory()
                                    scope.launch { snackbarHostState.showSnackbar("Chat history মুছে ফেলা হয়েছে।") }
                                },
                                onExportHistory = { viewModel.exportChatHistoryText() }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.VOICE -> if (selected) Icons.Filled.Mic else Icons.Outlined.Mic
    MainTab.PERMISSIONS -> if (selected) Icons.Filled.Security else Icons.Outlined.Security
    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
private fun VoiceScreen(
    state: MainUiState,
    hudRunning: Boolean,
    wakeRunning: Boolean,
    agentState: AgentExecutionState,
    onToggleListen: () -> Unit,
    onSendText: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleAgentMode: () -> Unit,
    onTriggerScreenVision: (String) -> Unit,
    onConfirmAgentStep: (Boolean) -> Unit,
    onStopAgent: () -> Unit,
    onDismissAgent: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickChips = remember {
        listOf(
            "একটা joke বলো",
            "WhatsApp খোলো",
            "এখন কয়টা বাজে?",
            "টর্চ জ্বালাও",
            "আওয়াজ বাড়াও"
        )
    }

    LaunchedEffect(state.chatMessages.size, state.streamingAssistantText.length) {
        val total = state.chatMessages.size + if (state.streamingAssistantText.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.settings.personaName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = SmftaCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.settings.language == "bn-BD") "বাংলা / Banglish" else "English (US)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaMutedText
                    )
                    if (hudRunning) {
                        StatusPill("HUD", SmftaSuccess)
                    }
                    if (wakeRunning) {
                        StatusPill("Hey SMFTA", SmftaTerracottaSoft)
                    }
                }
            }

            OutlinedButton(
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("language_quick_toggle"),
                border = BorderStroke(1.dp, SmftaBorderSubtle),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (state.settings.language == "bn-BD") "BN" else "EN",
                    color = SmftaTerracotta,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Phase 4 Commercial License Activation Gate (only shown if Commercial mode is unlicensed)
        CommercialLicenseGateBanner(
            status = state.licenseStatus,
            onOpenSettings = onOpenSettings
        )

        // No-key honest banner (Section 7.5)
        AnimatedVisibility(visible = !state.hasApiKey && state.licenseStatus.isLicensed) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
                border = BorderStroke(1.dp, SmftaWarning.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = SmftaWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_key_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SmftaCream,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("banner_open_settings")
                    ) {
                        Text(stringResource(R.string.action_open_settings), color = SmftaTerracotta)
                    }
                }
            }
        }

        // Phase 3 Multi-Step Agent live card (step log + confirmation gate + Stop button)
        AgentExecutionCard(
            agentState = agentState,
            onConfirm = onConfirmAgentStep,
            onStop = onStopAgent,
            onDismiss = onDismissAgent
        )

        // Animated Orb Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VoiceOrb(
                orbState = state.orbState,
                rmsNormalized = state.rmsNormalized,
                onClick = onToggleListen
            )

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = when (state.orbState) {
                        OrbState.IDLE -> SmftaSurfaceElevated
                        OrbState.LISTENING -> SmftaTerracotta.copy(alpha = 0.22f)
                        OrbState.THINKING -> SmftaWarning.copy(alpha = 0.20f)
                        OrbState.SPEAKING -> SmftaSuccess.copy(alpha = 0.20f)
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = state.orbState.labelBn,
                        style = MaterialTheme.typography.labelLarge,
                        color = when (state.orbState) {
                            OrbState.IDLE -> SmftaMutedText
                            OrbState.LISTENING -> SmftaTerracottaSoft
                            OrbState.THINKING -> SmftaWarning
                            OrbState.SPEAKING -> SmftaSuccess
                        },
                        modifier = Modifier
                            .testTag("orb_state_label")
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Button(
                    onClick = onToggleListen,
                    modifier = Modifier.testTag("start_stop_listen_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.orbState == OrbState.IDLE) SmftaTerracotta else SmftaDanger,
                        contentColor = SmftaBgDark
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (state.orbState == OrbState.IDLE) Icons.Filled.Mic else Icons.Filled.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.orbState == OrbState.IDLE) {
                            stringResource(R.string.action_start_listening)
                        } else {
                            stringResource(R.string.action_stop)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (state.liveTranscript.isNotBlank()) {
                Text(
                    text = "“${state.liveTranscript}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SmftaCream,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .testTag("live_transcript_text")
                        .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                )
            }

            if (state.speechStatusNote.isNotBlank()) {
                Text(
                    text = state.speechStatusNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = SmftaWarning,
                    modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
                )
            }

            if (state.showAccessibilityHint) {
                TextButton(
                    onClick = onOpenPermissions,
                    modifier = Modifier.testTag("hint_open_permissions")
                ) {
                    Text("Permissions-এ গিয়ে Accessibility চালু করুন →", color = SmftaTerracotta)
                }
            }
        }

        // Phase 3 Tool Row (Screen Vision + Multi-Step Agent toggle) + Quick-Command Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = {
                    val q = textInput
                    if (q.isNotBlank()) textInput = ""
                    onTriggerScreenVision(q)
                },
                modifier = Modifier.testTag("screen_vision_button"),
                leadingIcon = {
                    Icon(Icons.Filled.RemoveRedEye, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(16.dp))
                },
                label = { Text("Screen Vision", color = SmftaTerracottaSoft, style = MaterialTheme.typography.labelMedium) },
                colors = AssistChipDefaults.assistChipColors(containerColor = SmftaSurfaceElevated),
                border = BorderStroke(1.dp, SmftaTerracotta.copy(alpha = 0.6f))
            )

            FilterChip(
                selected = state.agentModeEnabled,
                onClick = onToggleAgentMode,
                modifier = Modifier.testTag("agent_mode_toggle"),
                leadingIcon = {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.agentModeEnabled) SmftaBgDark else SmftaTerracotta,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (state.agentModeEnabled) "Agent: চালু" else "Agent মোড") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SmftaTerracotta,
                    selectedLabelColor = SmftaBgDark,
                    containerColor = SmftaSurfaceDark,
                    labelColor = SmftaCream
                )
            )

            quickChips.forEachIndexed { idx, chipText ->
                AssistChip(
                    onClick = { onSendText(chipText) },
                    modifier = Modifier.testTag("quick_chip_$idx"),
                    label = { Text(chipText, color = SmftaCream, style = MaterialTheme.typography.labelMedium) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = SmftaSurfaceDark),
                    border = BorderStroke(1.dp, SmftaBorderSubtle)
                )
            }
        }

        // Chat History List
        if (state.chatMessages.isEmpty() && state.streamingAssistantText.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "বাংলা, Banglish বা English-এ কথা বলুন",
                        style = MaterialTheme.typography.titleMedium,
                        color = SmftaCream
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "উদাহরণ: “WhatsApp খোলো”, “সকাল ৭টায় alarm দাও”, “Screen Vision” বা “Agent মোড” চালু করে ধাপে ধাপে কাজ করান।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SmftaMutedText
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_history_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(state.chatMessages, key = { it.id }) { msg ->
                    ChatBubble(message = msg)
                }
                if (state.streamingAssistantText.isNotEmpty()) {
                    item(key = "streaming_assistant") {
                        ChatBubble(
                            message = ChatMessage(
                                id = "streaming",
                                role = ChatRole.ASSISTANT,
                                text = state.streamingAssistantText + " ▌"
                            )
                        )
                    }
                }
            }
        }

        // Text Input Fallback Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = {
                    Text(
                        text = if (state.agentModeEnabled) "Multi-step Agent লক্ষ্য লিখুন…" else stringResource(R.string.input_hint),
                        color = SmftaMutedText
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (textInput.isNotBlank()) {
                            val toSend = textInput
                            textInput = ""
                            onSendText(toSend)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SmftaTerracotta,
                    unfocusedBorderColor = SmftaBorderSubtle,
                    focusedTextColor = SmftaCream,
                    unfocusedTextColor = SmftaCream,
                    cursorColor = SmftaTerracotta,
                    focusedContainerColor = SmftaSurfaceDark,
                    unfocusedContainerColor = SmftaSurfaceDark
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("text_command_input")
            )

            IconButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        val toSend = textInput
                        textInput = ""
                        onSendText(toSend)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SmftaTerracotta)
                    .testTag("send_command_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.cd_send_message),
                    tint = SmftaBgDark
                )
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun VoiceOrb(
    orbState: OrbState,
    rmsNormalized: Float,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "smfta_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.IDLE -> 2200
                    OrbState.LISTENING -> 650
                    OrbState.THINKING -> 950
                    OrbState.SPEAKING -> 550
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )
    val smoothRms by animateFloatAsState(targetValue = rmsNormalized, label = "rms_anim")
    val orbDescription = "${stringResource(R.string.cd_voice_orb)}: ${orbState.labelBn}"

    val accentColor = when (orbState) {
        OrbState.IDLE -> SmftaTerracotta
        OrbState.LISTENING -> SmftaTerracottaSoft
        OrbState.THINKING -> SmftaWarning
        OrbState.SPEAKING -> SmftaSuccess
    }

    Box(
        modifier = Modifier
            .size(124.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("voice_orb_button")
            .semantics { contentDescription = orbDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.32f
            val dynamicBoost = if (orbState == OrbState.LISTENING) smoothRms * 16f else 0f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent),
                    center = center,
                    radius = (baseRadius * 1.55f * pulse) + dynamicBoost
                ),
                radius = (baseRadius * 1.55f * pulse) + dynamicBoost,
                center = center
            )

            if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.48f),
                    radius = (baseRadius * 1.24f * pulse) + dynamicBoost * 0.7f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            if (orbState == OrbState.THINKING) {
                drawArc(
                    color = accentColor,
                    startAngle = rotation,
                    sweepAngle = 115f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawCircle(
                color = accentColor,
                radius = baseRadius * (if (orbState == OrbState.IDLE) 1f else pulse.coerceAtMost(1.05f)),
                center = center
            )

            drawCircle(
                color = SmftaSurfaceDark,
                radius = baseRadius * 0.78f,
                center = center
            )
        }

        Icon(
            imageVector = if (orbState == OrbState.IDLE) Icons.Filled.Mic else Icons.Filled.Stop,
            contentDescription = null,
            tint = SmftaCream,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    val isBlock = message.role == ChatRole.SYSTEM_BLOCK
    val isInfo = message.role == ChatRole.SYSTEM_INFO

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = when {
                isUser -> SmftaTerracotta.copy(alpha = 0.22f)
                isBlock -> SmftaDanger.copy(alpha = 0.14f)
                isInfo -> SmftaWarning.copy(alpha = 0.12f)
                else -> SmftaSurfaceDark
            },
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isUser -> SmftaTerracotta.copy(alpha = 0.5f)
                    isBlock -> SmftaDanger.copy(alpha = 0.6f)
                    isInfo -> SmftaWarning.copy(alpha = 0.45f)
                    else -> SmftaBorderSubtle
                }
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isBlock) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Safety Block",
                        tint = SmftaDanger,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SmftaCream
                )
            }
        }
    }
}

@Composable
private fun PermissionsScreen(
    permissions: PermissionSnapshot,
    onRequestMic: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Permissions ও নিরাপত্তা",
            style = MaterialTheme.typography.headlineMedium,
            color = SmftaCream
        )
        Text(
            text = "প্রতিটি permission-এর live status নিচে দেখানো হচ্ছে। Screen Vision-এর MediaProjection অনুমতি প্রতিটি সেশনে আলাদাভাবে চাওয়া হয়।",
            style = MaterialTheme.typography.bodyMedium,
            color = SmftaMutedText
        )

        PermissionCard(
            title = "Microphone (Voice শোনা ও Offline Wake Word)",
            subtitle = "Voice command এবং অফলাইন “Hey SMFTA” (Vosk) শোনার জন্য। না দিলে নিচে লিখে command দিতে পারবেন।",
            granted = permissions.micGranted,
            icon = Icons.Filled.Mic,
            actionLabel = if (permissions.micGranted) "চালু আছে" else "অনুমতি দিন",
            testTag = "perm_mic_button",
            onAction = onRequestMic
        )

        PermissionCard(
            title = "Notifications (Android 13+)",
            subtitle = "Floating HUD, Offline Wake Word ও Screen Vision-এর দৃশ্যমান Stop notification দেখানোর জন্য।",
            granted = permissions.notificationsGranted,
            icon = Icons.Filled.Notifications,
            actionLabel = if (permissions.notificationsGranted) "চালু আছে" else "অনুমতি দিন",
            testTag = "perm_notif_button",
            onAction = onRequestNotifications
        )

        PermissionCard(
            title = "Display Over Other Apps (Floating HUD)",
            subtitle = "অন্য app-এর উপরে ভাসমান SMFTA orb দেখানোর জন্য।",
            granted = permissions.overlayGranted,
            icon = Icons.Filled.Layers,
            actionLabel = if (permissions.overlayGranted) "Settings খুলুন" else "Overlay চালু করুন",
            testTag = "perm_overlay_button",
            onAction = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )

        PermissionCard(
            title = "Accessibility Service (ফোন কন্ট্রোল ও Agent)",
            subtitle = "Back, Home, Recents, Notifications, Click-by-text, Safe Type, Scroll এবং Multi-Step Agent-এর জন্য। Password/OTP/Payment স্ক্রিনে কখনো চলে না।",
            granted = permissions.accessibilityEnabled,
            icon = Icons.Filled.AccessibilityNew,
            actionLabel = if (permissions.accessibilityEnabled) "চালু আছে (Settings)" else "Accessibility খুলুন",
            testTag = "perm_accessibility_button",
            onAction = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
            border = BorderStroke(1.dp, SmftaTerracotta.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "APK sideload করলে Accessibility আটকে গেলে করণীয়:",
                    style = MaterialTheme.typography.titleMedium,
                    color = SmftaTerracottaSoft
                )
                Text(
                    text = "১. নিচের বাটনে চাপুন → App info খুলবে।\n" +
                        "২. উপরের ডান কোণে ⋮ (তিন ডট) মেনু চাপুন।\n" +
                        "৩. “Allow restricted settings” চালু করে PIN/fingerprint দিন।\n" +
                        "৪. এরপর ফিরে এসে Accessibility চালু করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SmftaCream
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.testTag("open_app_info_button"),
                    border = BorderStroke(1.dp, SmftaTerracotta)
                ) {
                    Text("SMFTA Voice App Info খুলুন", color = SmftaTerracotta)
                }
            }
        }

        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("refresh_permissions_button"),
            border = BorderStroke(1.dp, SmftaBorderSubtle)
        ) {
            Text("Status পুনরায় যাচাই করুন", color = SmftaCream)
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: ImageVector,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, if (granted) SmftaSuccess.copy(alpha = 0.45f) else SmftaBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(22.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = SmftaCream, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = if (granted) "অনুমোদিত" else "বন্ধ",
                    tint = if (granted) SmftaSuccess else SmftaWarning,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SmftaMutedText)
            Button(
                onClick = onAction,
                modifier = Modifier.testTag(testTag),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (granted) SmftaSurfaceElevated else SmftaTerracotta,
                    contentColor = if (granted) SmftaCream else SmftaBgDark
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    state: MainUiState,
    hudRunning: Boolean,
    wakeStats: WakeWordStats,
    wakeModelState: WakeModelDownloadState,
    onSaveSettings: (AppSettings) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onToggleHud: (Boolean) -> Unit,
    onDownloadWakeModel: () -> Unit,
    onDeleteWakeModel: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onMarkWakeFalseTrigger: () -> Unit,
    onAddMemory: (MemoryCategory, String, String) -> String?,
    onUpdateMemory: (String, MemoryCategory, String, String) -> String?,
    onDeleteMemory: (String) -> Unit,
    onSelectLicenseMode: (LicenseMode) -> Unit,
    onActivateLicenseKey: (String) -> String?,
    onDeactivateLicenseKey: () -> Unit,
    onRefreshLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onClearHistory: () -> Unit,
    onExportHistory: () -> String
) {
    val context = LocalContext.current
    var baseUrl by remember(state.settings.baseUrl) { mutableStateOf(state.settings.baseUrl) }
    var model by remember(state.settings.model) { mutableStateOf(state.settings.model) }
    var visionModel by remember(state.settings.visionModel) { mutableStateOf(state.settings.visionModel) }
    var personaName by remember(state.settings.personaName) { mutableStateOf(state.settings.personaName) }
    var language by remember(state.settings.language) { mutableStateOf(state.settings.language) }
    var ttsEnabled by remember(state.settings.ttsEnabled) { mutableStateOf(state.settings.ttsEnabled) }
    var voiceGender by remember(state.settings.ttsVoiceGender) { mutableStateOf(state.settings.ttsVoiceGender) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SmftaSurfaceDark,
            title = { Text("Chat history মুছবেন?", color = SmftaCream) },
            text = { Text("সংরক্ষিত সব কথোপকথন স্থায়ীভাবে মুছে যাবে।", color = SmftaMutedText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("মুছে ফেলুন", color = SmftaDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("বাতিল", color = SmftaCream)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = SmftaCream
        )

        // AI Provider Section
        SettingsSectionCard(title = "AI Provider (BYO API Key)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderPreset.entries.forEach { preset ->
                    val selected = when (preset) {
                        ProviderPreset.GROQ -> baseUrl.trimEnd('/') == ProviderPreset.GROQ.baseUrl
                        ProviderPreset.GEMINI -> baseUrl.trimEnd('/') == ProviderPreset.GEMINI.baseUrl
                        ProviderPreset.CUSTOM -> baseUrl.trimEnd('/') != ProviderPreset.GROQ.baseUrl &&
                            baseUrl.trimEnd('/') != ProviderPreset.GEMINI.baseUrl
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (preset != ProviderPreset.CUSTOM) {
                                baseUrl = preset.baseUrl
                                model = preset.defaultModel
                                visionModel = preset.defaultVisionModel
                            }
                        },
                        modifier = Modifier.testTag("preset_${preset.name.lowercase()}"),
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmftaTerracotta,
                            selectedLabelColor = SmftaBgDark,
                            containerColor = SmftaSurfaceElevated,
                            labelColor = SmftaCream
                        )
                    )
                }
            }

            SmftaTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = "Base URL (trailing slash ছাড়া)",
                testTag = "settings_base_url"
            )
            SmftaTextField(
                value = model,
                onValueChange = { model = it },
                label = "Chat Model",
                testTag = "settings_model"
            )
            SmftaTextField(
                value = visionModel,
                onValueChange = { visionModel = it },
                label = "Vision Model (Screen Vision — যেমন gemini-2.5-flash)",
                testTag = "settings_vision_model"
            )
            if (baseUrl.contains("api.groq.com", ignoreCase = true) &&
                visionModel.contains("gemini", ignoreCase = true)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Groq server-এ Gemini model চলে না। Vision-এর জন্য নিচের model বসান বা Gemini preset নিন:",
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaWarning,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { visionModel = "meta-llama/llama-4-scout-17b-16e-instruct" },
                        modifier = Modifier.testTag("use_groq_vision_model_button")
                    ) {
                        Text("llama-4-scout", color = SmftaTerracotta)
                    }
                }
            }

            HorizontalDivider(color = SmftaBorderSubtle)

            Text(
                text = if (state.hasApiKey) {
                    "সংরক্ষিত API Key (Keystore AES-GCM): ${state.maskedApiKey}"
                } else {
                    "এখনো কোনো API Key সেট করা হয়নি"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (state.hasApiKey) SmftaSuccess else SmftaWarning
            )

            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                label = { Text("নতুন API Key বসান") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = smftaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_api_key_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (apiKeyDraft.isNotBlank()) {
                            onSaveApiKey(apiKeyDraft)
                            apiKeyDraft = ""
                        }
                    },
                    enabled = apiKeyDraft.isNotBlank(),
                    modifier = Modifier.testTag("save_api_key_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
                ) {
                    Text("Key Save করুন")
                }
                if (state.hasApiKey) {
                    OutlinedButton(
                        onClick = onClearApiKey,
                        modifier = Modifier.testTag("clear_api_key_button"),
                        border = BorderStroke(1.dp, SmftaDanger)
                    ) {
                        Text("Key মুছুন", color = SmftaDanger)
                    }
                }
            }
        }

        // Voice, Language & Persona Section
        SettingsSectionCard(title = "ভাষা, Persona ও TTS") {
            SmftaTextField(
                value = personaName,
                onValueChange = { personaName = it },
                label = "Assistant-এর নাম (Persona)",
                testTag = "settings_persona_name"
            )

            Text("Speech Recognition ভাষা", style = MaterialTheme.typography.labelMedium, color = SmftaMutedText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("bn-BD" to "বাংলা (bn-BD)", "en-US" to "English (en-US)").forEach { (code, label) ->
                    FilterChip(
                        selected = language == code,
                        onClick = { language = code },
                        modifier = Modifier.testTag("lang_$code"),
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmftaTerracotta,
                            selectedLabelColor = SmftaBgDark,
                            containerColor = SmftaSurfaceElevated,
                            labelColor = SmftaCream
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Voice উত্তর শোনান (TTS)", style = MaterialTheme.typography.bodyLarge, color = SmftaCream)
                    if (state.ttsStatusNote.isNotBlank()) {
                        Text(state.ttsStatusNote, style = MaterialTheme.typography.labelMedium, color = SmftaMutedText)
                    }
                }
                Switch(
                    checked = ttsEnabled,
                    onCheckedChange = { ttsEnabled = it },
                    modifier = Modifier.testTag("settings_tts_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SmftaBgDark,
                        checkedTrackColor = SmftaTerracotta
                    )
                )
            }

            if (ttsEnabled) {
                Text("TTS Voice পছন্দ (ফোনে available voice অনুযায়ী)", style = MaterialTheme.typography.labelMedium, color = SmftaMutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceGender.entries.forEach { gender ->
                        FilterChip(
                            selected = voiceGender == gender,
                            onClick = { voiceGender = gender },
                            modifier = Modifier.testTag("voice_gender_${gender.key}"),
                            label = { Text(gender.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SmftaTerracotta,
                                selectedLabelColor = SmftaBgDark,
                                containerColor = SmftaSurfaceElevated,
                                labelColor = SmftaCream
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSaveSettings(
                        state.settings.copy(
                            baseUrl = baseUrl,
                            model = model,
                            visionModel = visionModel,
                            personaName = personaName,
                            language = language,
                            ttsEnabled = ttsEnabled,
                            ttsVoiceGender = voiceGender
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_all_settings_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
            ) {
                Text("সব Settings সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }
        }

        // Phase 2: Offline Wake Word Section
        WakeWordSettingsSection(
            downloadState = wakeModelState,
            stats = wakeStats,
            onDownloadModel = onDownloadWakeModel,
            onDeleteModel = onDeleteWakeModel,
            onToggleWakeWord = onToggleWakeWord,
            onMarkFalseTrigger = onMarkWakeFalseTrigger
        )

        // Phase 1: Floating HUD Control
        SettingsSectionCard(title = "Floating HUD") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hudRunning) "ভাসমান Orb এখন চালু আছে" else "ভাসমান Orb বন্ধ আছে",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (hudRunning) SmftaSuccess else SmftaCream
                    )
                    Text(
                        text = "Tap → শুনবে, Long-press → বন্ধ হবে (Notification থেকেও বন্ধ করা যাবে)।",
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaMutedText
                    )
                }
                Switch(
                    checked = hudRunning,
                    onCheckedChange = onToggleHud,
                    modifier = Modifier.testTag("settings_hud_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SmftaBgDark,
                        checkedTrackColor = SmftaTerracotta
                    )
                )
            }
        }

        // Phase 3: Local Memory Manager
        LocalMemorySettingsSection(
            memories = state.memories,
            onAddMemory = onAddMemory,
            onUpdateMemory = onUpdateMemory,
            onDeleteMemory = onDeleteMemory
        )

        // Phase 4: Licensing Section
        LicenseSettingsSection(
            status = state.licenseStatus,
            onSelectMode = onSelectLicenseMode,
            onActivateKey = onActivateLicenseKey,
            onDeactivateKey = onDeactivateLicenseKey
        )

        // Section 10.3: Action Log Viewer
        ActionLogSettingsSection(
            logs = state.actionLogs,
            onRefreshLogs = onRefreshLogs,
            onClearLogs = onClearLogs
        )

        // Chat History Clear & Export
        SettingsSectionCard(title = "Chat History") {
            Text(
                text = "মোট সংরক্ষিত বার্তা: ${state.chatMessages.size}টি (Local internal storage)",
                style = MaterialTheme.typography.bodyMedium,
                color = SmftaMutedText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val exported = onExportHistory()
                        if (exported.isNotBlank()) {
                            shareExportedHistory(context, exported)
                        }
                    },
                    enabled = state.chatMessages.isNotEmpty(),
                    modifier = Modifier.testTag("export_history_button"),
                    border = BorderStroke(1.dp, SmftaTerracotta)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export করুন", color = SmftaTerracotta)
                }

                OutlinedButton(
                    onClick = { showClearDialog = true },
                    enabled = state.chatMessages.isNotEmpty(),
                    modifier = Modifier.testTag("clear_history_button"),
                    border = BorderStroke(1.dp, SmftaDanger)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = SmftaDanger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear করুন", color = SmftaDanger)
                }
            }
        }

        // Honest App Version & Full Runtime Status Card (Section 13.1 & 13.2)
        SettingsSectionCard(title = "App তথ্য (Honest Status)") {
            val wakeStatusLabel = when (wakeModelState) {
                is WakeModelDownloadState.Ready -> "প্রস্তুত (${if (wakeStats.isRunning) "চালু" else "বন্ধ"})"
                is WakeModelDownloadState.Downloading -> "ডাউনলোড হচ্ছে"
                WakeModelDownloadState.Extracting -> "Extract হচ্ছে"
                is WakeModelDownloadState.Error -> "ত্রুটি"
                WakeModelDownloadState.NotDownloaded -> "মডেল ডাউনলোড করা হয়নি"
            }
            Text(
                text = "App: SMFTA Voice (${BuildConfig.VERSION_NAME})\n" +
                    "Package: ${BuildConfig.APPLICATION_ID}\n" +
                    "Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})\n" +
                    "Keystore API Key: ${if (state.hasApiKey) "Encrypted সংরক্ষিত" else "সেট করা হয়নি"}\n" +
                    "Accessibility Control: ${if (state.permissions.accessibilityEnabled) "চালু" else "বন্ধ"}\n" +
                    "Offline Wake Word: $wakeStatusLabel\n" +
                    "License Mode: ${state.licenseStatus.mode.labelBn}\n" +
                    "Scope: Phases 1–4 implemented & unit-tested; device-এ যাচাই ফোনে চালালে সম্পূর্ণ হবে।\n" +
                    "Note: API key শুধু এই ফোনের Keystore-এ encrypted থাকে; app uninstall করলে key মুছে যাবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = SmftaMutedText,
                modifier = Modifier.testTag("honest_status_summary")
            )
        }

        Spacer(Modifier.navigationBarsPadding().height(8.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, SmftaBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = SmftaTerracottaSoft)
            content()
        }
    }
}

@Composable
private fun SmftaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        colors = smftaTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun smftaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SmftaTerracotta,
    unfocusedBorderColor = SmftaBorderSubtle,
    focusedLabelColor = SmftaTerracotta,
    unfocusedLabelColor = SmftaMutedText,
    focusedTextColor = SmftaCream,
    unfocusedTextColor = SmftaCream,
    cursorColor = SmftaTerracotta
)

private fun shareExportedHistory(context: Context, content: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "SMFTA Voice Chat History")
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Chat history export করুন"))
}
