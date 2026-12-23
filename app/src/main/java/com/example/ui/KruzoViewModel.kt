package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.KruzoEngine
import com.example.data.AiProvider
import com.example.data.ChatMessage
import com.example.data.ConnectionTestState
import com.example.data.ExamTrack
import com.example.data.FocusStats
import com.example.data.GoalCategory
import com.example.data.GoalItem
import com.example.data.HabitItem
import com.example.data.KruzoConfig
import com.example.data.KruzoPalette
import com.example.data.KruzoPersona
import com.example.data.KruzoStore
import com.example.data.OfflineNote
import com.example.data.OrbType
import com.example.data.OverlayStyle
import com.example.data.PromptCategory
import com.example.data.PromptTemplate
import com.example.data.ProteinLogEntry
import com.example.data.StudyLanguage
import com.example.data.StudyState
import com.example.data.StudyStore
import com.example.data.VoiceGender
import com.example.data.VoicePackState
import com.example.data.VoiceTone
import com.example.data.offlineGoalBreakdown
import com.example.service.KruzoOverlayService
import com.example.ui.theme.AppFontStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KruzoViewModel(application: Application) : AndroidViewModel(application) {
    private val store = KruzoStore(application)
    private val studyStore = StudyStore(application)
    val engine = KruzoEngine(application, store)

    val studyState: StateFlow<StudyState> = studyStore.studyStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyState()
    )

    val config: StateFlow<KruzoConfig> = store.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KruzoConfig()
    )

    val messages: StateFlow<List<ChatMessage>> = store.messagesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val notes: StateFlow<List<OfflineNote>> = store.notesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val promptTemplates: StateFlow<List<PromptTemplate>> = store.promptTemplatesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val focusStats: StateFlow<FocusStats> = store.focusStatsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusStats()
    )

    val goals: StateFlow<List<GoalItem>> = store.goalsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val habits: StateFlow<List<HabitItem>> = store.habitsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _breakingDownGoalId = MutableStateFlow<String?>(null)
    val breakingDownGoalId: StateFlow<String?> = _breakingDownGoalId.asStateFlow()

    private val _activeFocusTarget = MutableStateFlow<Triple<String, String, String>?>(null)
    // Triple(goalId, milestoneId, displayTitle)
    val activeFocusTarget: StateFlow<Triple<String, String, String>?> = _activeFocusTarget.asStateFlow()

    val isListening: StateFlow<Boolean> = engine.isListening
    val isSpeaking: StateFlow<Boolean> = engine.isSpeaking
    val isThinking: StateFlow<Boolean> = engine.isThinking
    val liveConnected: StateFlow<Boolean> = engine.liveConnected
    val audioLevel: StateFlow<Float> = engine.audioLevel
    val isVoiceMuted: StateFlow<Boolean> = engine.isVoiceMuted
    val activeVoiceLabel: StateFlow<String> = engine.activeVoiceLabel
    val activeVoiceIsNeural: StateFlow<Boolean> = engine.activeVoiceIsNeural
    val voicePackState: StateFlow<VoicePackState> = engine.voicePackState

    private val _latestReply = MutableStateFlow("")
    val latestReply: StateFlow<String> = _latestReply.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _testState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val testState: StateFlow<ConnectionTestState> = _testState.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    init {
        engine.onVoiceUsageSeconds = { sec ->
            viewModelScope.launch { studyStore.recordVoiceUsageSeconds(sec) }
        }
        viewModelScope.launch {
            store.configFlow.collect { cfg ->
                engine.applyVoiceTuning(
                    rate = cfg.ttsRate,
                    pitch = cfg.ttsPitch,
                    gender = cfg.voiceGender,
                    localeTag = studyState.value.language.speechLocale
                )
                studyStore.ensureReferralCode(cfg.userName)
            }
        }
        viewModelScope.launch {
            studyStore.studyStateFlow.collect { state ->
                val cfg = config.value
                engine.applyVoiceTuning(
                    rate = cfg.ttsRate,
                    pitch = cfg.ttsPitch,
                    gender = cfg.voiceGender,
                    localeTag = state.language.speechLocale
                )
            }
        }
    }

    fun isOfflineNow(cfg: KruzoConfig): Boolean =
        cfg.forceOfflineMode || !engine.isOnline() || !cfg.hasAnyActiveKey

    fun setVaultUnlocked(unlocked: Boolean) {
        _vaultUnlocked.value = unlocked
    }

    fun triggerVoice() {
        val cfg = config.value
        if (isSpeaking.value && !liveConnected.value) {
            engine.stopSpeaking()
            return
        }
        if (isListening.value && !liveConnected.value) {
            engine.stopListening()
            _latestReply.value = "Listening stopped."
            return
        }
        val canUseLive = !cfg.forceOfflineMode &&
            engine.isOnline() &&
            cfg.provider == AiProvider.GEMINI &&
            cfg.activeApiKey.isNotBlank() &&
            cfg.useGeminiLiveVoice

        if (canUseLive) {
            if (liveConnected.value) {
                engine.stopGeminiLive()
                _latestReply.value = "Gemini Live paused."
            } else {
                engine.startGeminiLive(cfg, viewModelScope) { status ->
                    _latestReply.value = status
                }
            }
        } else {
            engine.listen(
                speechLocaleTag = studyState.value.language.speechLocale,
                onResult = { spoken -> sendPrompt(spoken) },
                onError = { err -> _latestReply.value = err }
            )
        }
    }

    private fun withHinglishStudyContext(cfg: KruzoConfig): KruzoConfig {
        val study = studyState.value
        val langHint = when (study.language) {
            StudyLanguage.HINGLISH -> "Reply in warm, clear Hinglish (Hindi words written in English letters) tailored for an Indian ${study.examTrack.label} student. Keep sessions crisp with a clear finish line."
            StudyLanguage.HINDI -> "Reply in simple, natural Hindi (Devanagari) tailored for an Indian ${study.examTrack.label} student."
            StudyLanguage.ENGLISH -> "Reply in simple Indian English tailored for a ${study.examTrack.label} student."
        }
        val mergedPrompt = "${cfg.resolvedVoiceSystemPrompt}\n$langHint"
        return cfg.copy(persona = KruzoPersona.CUSTOM, customSystemPrompt = mergedPrompt)
    }

    fun sendPrompt(prompt: String, speakReply: Boolean = true, saveUserMessage: Boolean = true) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            if (saveUserMessage) studyStore.recordQuestionAsked()
            _streamingReply.value = ""
            val reply = engine.askStreaming(
                prompt = cleaned,
                cfg = withHinglishStudyContext(config.value),
                history = messages.value,
                saveUserMessage = saveUserMessage,
                onPartial = { partial ->
                    _streamingReply.value = partial
                    _latestReply.value = partial
                }
            )
            _streamingReply.value = ""
            _latestReply.value = reply
            if (speakReply && config.value.autoSpeakReplies) engine.speak(reply, config.value)
        }
    }

    fun sendPhotoQuestion(bitmap: Bitmap, question: String, speakReply: Boolean = true) {
        viewModelScope.launch {
            studyStore.recordQuestionAsked()
            val reply = engine.askWithImage(
                bitmap = bitmap,
                question = question,
                cfg = withHinglishStudyContext(config.value),
                lowDataMode = studyState.value.lowDataMode
            )
            _latestReply.value = reply
            if (speakReply && config.value.autoSpeakReplies) engine.speak(reply, config.value)
        }
    }

    fun runDailyBrief(speakAloud: Boolean = true) {
        viewModelScope.launch {
            val brief = engine.buildDailyBriefText(config.value.userName)
            store.addMessage(false, brief, "BRIEF")
            _latestReply.value = brief
            if (speakAloud) engine.speak(brief, config.value)
        }
    }

    fun regenerateLastReply() {
        val lastUserMsg = messages.value.lastOrNull { it.isUser } ?: return
        sendPrompt(lastUserMsg.text, speakReply = config.value.autoSpeakReplies, saveUserMessage = false)
    }

    fun speak(text: String) = engine.speak(text, config.value)
    fun playHumanVoice(text: String) =
        engine.playHumanVoice(text, config.value, studyState.value.language.speechLocale)
    fun toggleVoiceMute() = engine.toggleVoiceMute()
    fun previewVoice(
        text: String,
        rate: Float,
        pitch: Float,
        gender: VoiceGender,
        voiceName: String = gender.defaultGeminiVoice,
        warmth: Float = config.value.voiceWarmth,
        tone: VoiceTone = config.value.voiceTone
    ) {
        engine.applyVoiceTuning(
            rate = rate,
            pitch = pitch,
            gender = gender,
            localeTag = studyState.value.language.speechLocale,
            voiceName = voiceName,
            warmth = warmth,
            tone = tone
        )
        val previewCfg = config.value.copy(
            ttsRate = rate,
            ttsPitch = pitch,
            voiceGender = gender,
            geminiVoiceName = voiceName,
            voiceWarmth = warmth,
            voiceTone = tone
        )
        engine.speak(text, previewCfg)
    }
    fun stopSpeaking() = engine.stopSpeaking()

    fun refreshVoicePackStatus(overrideCfg: KruzoConfig = config.value) {
        engine.refreshVoicePackStatus(overrideCfg)
    }

    fun downloadOfflineVoicePack(overrideCfg: KruzoConfig = config.value) {
        engine.downloadOfflineVoicePack(overrideCfg)
    }

    fun cancelVoicePackDownload() {
        engine.cancelVoicePackDownload()
    }

    fun saveVoiceTuning(
        rate: Float,
        pitch: Float,
        autoSpeak: Boolean,
        gender: VoiceGender? = null,
        voiceName: String? = null,
        warmth: Float = config.value.voiceWarmth,
        tone: VoiceTone = config.value.voiceTone
    ) = viewModelScope.launch {
        val targetGender = gender ?: config.value.voiceGender
        val targetVoice = voiceName ?: config.value.geminiVoiceName
        store.saveVoiceTuning(
            rate = rate,
            pitch = pitch,
            autoSpeak = autoSpeak,
            gender = targetGender,
            voiceName = targetVoice,
            warmth = warmth,
            tone = tone
        )
        engine.applyVoiceTuning(
            rate = rate,
            pitch = pitch,
            gender = targetGender,
            localeTag = studyState.value.language.speechLocale,
            voiceName = targetVoice,
            warmth = warmth,
            tone = tone
        )
    }

    fun setVoiceGender(gender: VoiceGender) = viewModelScope.launch {
        store.setVoiceGender(gender)
        engine.applyVoiceTuning(
            rate = config.value.ttsRate,
            pitch = config.value.ttsPitch,
            gender = gender,
            localeTag = studyState.value.language.speechLocale,
            voiceName = gender.defaultGeminiVoice,
            warmth = config.value.voiceWarmth,
            tone = config.value.voiceTone
        )
    }

    fun setOverlayStyle(style: OverlayStyle) = viewModelScope.launch {
        store.setOverlayStyle(style)
        syncOverlayIfRunning(hue = config.value.orbHue, style = style, name = config.value.displayOverlayName)
    }

    fun setHomeCompanionStyle(style: OverlayStyle) = viewModelScope.launch {
        store.setHomeCompanionStyle(style)
    }

    fun setBottomBarStyle(style: OverlayStyle) = viewModelScope.launch {
        store.setBottomBarStyle(style)
    }

    fun setAllCompanionStyles(style: OverlayStyle) = viewModelScope.launch {
        store.setAllCompanionStyles(style)
        syncOverlayIfRunning(hue = config.value.orbHue, style = style, name = config.value.displayOverlayName)
    }

    fun setOverlayCustomName(name: String) = viewModelScope.launch {
        val cleaned = name.trim().take(16)
        store.setOverlayCustomName(cleaned)
        val effective = cleaned.ifBlank { config.value.userName.trim() }.ifBlank { "Kruzo" }
        syncOverlayIfRunning(hue = config.value.orbHue, style = config.value.overlayStyle, name = effective)
    }

    fun setFontStyle(style: AppFontStyle) = viewModelScope.launch {
        store.setFontStyle(style)
    }

    suspend fun analyzeImage(bitmap: Bitmap): String = engine.describeImage(
        bitmap = bitmap,
        cfg = withHinglishStudyContext(config.value),
        lowDataMode = studyState.value.lowDataMode
    )

    fun setUserName(name: String) = viewModelScope.launch {
        store.setUserName(name)
        val effective = config.value.overlayCustomName.trim().ifBlank { name.trim() }.ifBlank { "Kruzo" }
        syncOverlayIfRunning(hue = config.value.orbHue, style = config.value.overlayStyle, name = effective)
    }

    fun setPalette(palette: KruzoPalette) = viewModelScope.launch {
        store.setPalette(palette)
        syncOverlayIfRunning(hue = palette.defaultHue, style = config.value.overlayStyle, name = config.value.displayOverlayName)
    }

    fun setPersona(persona: KruzoPersona, customPrompt: String? = null) = viewModelScope.launch {
        store.setPersona(persona, customPrompt)
    }

    fun saveOrb(type: OrbType, size: Float, hue: Float, border: Boolean) = viewModelScope.launch {
        store.saveOrb(type, size, hue, border)
        syncOverlayIfRunning(hue = hue, style = config.value.overlayStyle, name = config.value.displayOverlayName)
    }

    fun saveApiConfig(
        provider: AiProvider,
        apiKey: String,
        model: String,
        customUrl: String,
        useLive: Boolean,
        liveModel: String,
        voice: String
    ) = viewModelScope.launch {
        store.saveApiConfig(provider, apiKey, model, customUrl, useLive, liveModel, voice)
        _testState.value = ConnectionTestState.Idle
    }

    fun clearProviderKey(provider: AiProvider) = viewModelScope.launch {
        store.clearProviderKey(provider)
        _testState.value = ConnectionTestState.Idle
    }

    fun testApiConnection(
        provider: AiProvider,
        apiKey: String,
        model: String,
        customUrl: String
    ) = viewModelScope.launch {
        _testState.value = ConnectionTestState.Testing
        _testState.value = engine.testConnection(provider, apiKey, model, customUrl)
    }

    fun resetTestState() {
        _testState.value = ConnectionTestState.Idle
    }

    fun setToggle(name: String, value: Boolean) = viewModelScope.launch {
        store.setToggle(name, value)
        if (name == "biometric" && !value) {
            _vaultUnlocked.value = true
        }
        if (name == "overlay") {
            val ctx = getApplication<Application>()
            val intent = Intent(ctx, KruzoOverlayService::class.java).apply {
                putExtra(KruzoOverlayService.EXTRA_ORB_HUE, config.value.orbHue)
                putExtra(KruzoOverlayService.EXTRA_OVERLAY_STYLE, config.value.overlayStyle.name)
                putExtra(KruzoOverlayService.EXTRA_USER_NAME, config.value.displayOverlayName)
            }
            if (value && Settings.canDrawOverlays(ctx)) {
                runCatching { ContextCompat.startForegroundService(ctx, intent) }
            } else {
                runCatching { ctx.stopService(intent) }
            }
        }
    }

    fun syncOverlayPermission() {
        val ctx = getApplication<Application>()
        if (config.value.overlayEnabled && !Settings.canDrawOverlays(ctx)) {
            viewModelScope.launch { store.setToggle("overlay", false) }
            ctx.stopService(Intent(ctx, KruzoOverlayService::class.java))
        }
    }

    private fun syncOverlayIfRunning(hue: Float, style: OverlayStyle, name: String) {
        if (!config.value.overlayEnabled) return
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) return
        val intent = Intent(ctx, KruzoOverlayService::class.java).apply {
            putExtra(KruzoOverlayService.EXTRA_ORB_HUE, hue)
            putExtra(KruzoOverlayService.EXTRA_OVERLAY_STYLE, style.name)
            putExtra(KruzoOverlayService.EXTRA_USER_NAME, name)
        }
        runCatching { ContextCompat.startForegroundService(ctx, intent) }
    }

    fun clearChat() = viewModelScope.launch { store.clearChat() }
    fun editMessage(id: String, text: String) = viewModelScope.launch { store.editMessage(id, text) }
    fun deleteMessage(id: String) = viewModelScope.launch { store.deleteMessage(id) }
    fun togglePinMessage(id: String) = viewModelScope.launch { store.togglePinMessage(id) }

    fun saveNote(text: String) = viewModelScope.launch { store.saveNote(text) }
    fun updateNote(id: String, text: String) = viewModelScope.launch { store.updateNote(id, text) }
    fun deleteNote(id: String) = viewModelScope.launch { store.deleteNote(id) }
    fun clearNotes() = viewModelScope.launch { store.clearNotes() }

    fun savePromptTemplate(title: String, category: PromptCategory, body: String, existingId: String? = null) =
        viewModelScope.launch { store.savePromptTemplate(title, category, body, existingId) }

    fun deletePromptTemplate(id: String) = viewModelScope.launch { store.deletePromptTemplate(id) }

    fun toggleFavoritePrompt(id: String, isBuiltIn: Boolean) =
        viewModelScope.launch { store.toggleFavoritePrompt(id, isBuiltIn) }

    fun recordFocusSession(minutes: Int) = viewModelScope.launch { store.recordFocusSession(minutes) }

    fun setActiveFocusTarget(goalId: String, milestoneId: String, label: String) {
        _activeFocusTarget.value = Triple(goalId, milestoneId, label)
    }

    fun clearActiveFocusTarget() {
        _activeFocusTarget.value = null
    }

    fun completeActiveFocusTarget() = viewModelScope.launch {
        val target = _activeFocusTarget.value ?: return@launch
        val goal = goals.value.firstOrNull { it.id == target.first }
        val ms = goal?.milestones?.firstOrNull { it.id == target.second }
        if (ms != null && !ms.isDone) {
            store.toggleMilestone(target.first, target.second)
        }
        _activeFocusTarget.value = null
    }

    fun createGoal(title: String, category: GoalCategory, targetDate: String, autoBreakdown: Boolean) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val initialGoal = GoalItem(
                title = cleaned,
                category = category,
                targetDate = targetDate.trim(),
                milestones = if (autoBreakdown) offlineGoalBreakdown(cleaned, category) else emptyList()
            )
            store.saveGoal(initialGoal)
            if (autoBreakdown && !isOfflineNow(config.value)) {
                _breakingDownGoalId.value = initialGoal.id
                try {
                    val steps = engine.generateGoalBreakdown(cleaned, category, config.value)
                    store.replaceMilestones(initialGoal.id, steps)
                } finally {
                    _breakingDownGoalId.value = null
                }
            }
        }
    }

    fun aiBreakdownGoal(goal: GoalItem) {
        viewModelScope.launch {
            _breakingDownGoalId.value = goal.id
            try {
                val steps = engine.generateGoalBreakdown(goal.title, goal.category, config.value)
                store.replaceMilestones(goal.id, steps)
            } finally {
                _breakingDownGoalId.value = null
            }
        }
    }

    fun deleteGoal(id: String) = viewModelScope.launch { store.deleteGoal(id) }
    fun toggleMilestone(goalId: String, milestoneId: String) =
        viewModelScope.launch { store.toggleMilestone(goalId, milestoneId) }
    fun addMilestone(goalId: String, title: String) =
        viewModelScope.launch { store.addMilestone(goalId, title) }
    fun deleteMilestone(goalId: String, milestoneId: String) =
        viewModelScope.launch { store.deleteMilestone(goalId, milestoneId) }

    fun addHabit(title: String) = viewModelScope.launch { store.addHabit(title) }
    fun toggleHabitDate(habitId: String, isoDate: String) =
        viewModelScope.launch { store.toggleHabitDate(habitId, isoDate) }
    fun deleteHabit(habitId: String) = viewModelScope.launch { store.deleteHabit(habitId) }

    // --- Aaj ka Plan Actions ---
    fun setExamTrack(track: ExamTrack) = viewModelScope.launch { studyStore.setExamTrack(track) }
    fun setStudyLanguage(lang: StudyLanguage) = viewModelScope.launch { studyStore.setLanguage(lang) }
    fun setPrivacyToggle(key: String, value: Boolean) = viewModelScope.launch { studyStore.setPrivacyToggle(key, value) }
    fun setQuietHours(start: Int, end: Int, reminder: Int) =
        viewModelScope.launch { studyStore.setQuietHours(start, end, reminder) }

    fun markLessonDoneToday() = viewModelScope.launch { studyStore.markLessonDoneToday() }
    fun markDeadlinesCheckedToday() = viewModelScope.launch { studyStore.markDeadlinesCheckedToday() }
    fun markPocketCheckedToday() = viewModelScope.launch { studyStore.markPocketCheckedToday() }
    fun recordDailyQuiz(score: Int) = viewModelScope.launch { studyStore.recordDailyQuiz(score) }
    fun recordWeeklyTest(score: Int) = viewModelScope.launch { studyStore.recordWeeklyTest(score) }
    fun recordNoteShared() = viewModelScope.launch { studyStore.recordNoteShared() }
    fun recordAnswerShared() = viewModelScope.launch { studyStore.recordAnswerShared() }
    fun claimStreakReward(milestoneDays: Int) = viewModelScope.launch { studyStore.claimStreakReward(milestoneDays) }
    fun revealDailySurprise() = viewModelScope.launch { studyStore.revealDailySurprise() }
    fun setMonthlyBudget(amount: Int) = viewModelScope.launch { studyStore.setMonthlyBudget(amount) }
    fun addExpense(label: String, amount: Int) = viewModelScope.launch { studyStore.addExpense(label, amount) }
    fun deleteExpense(id: String) = viewModelScope.launch { studyStore.deleteExpense(id) }
    fun addDeadline(title: String, track: ExamTrack, dateIso: String) =
        viewModelScope.launch { studyStore.addDeadline(title, track, dateIso) }
    fun deleteDeadline(id: String) = viewModelScope.launch { studyStore.deleteDeadline(id) }

    // --- Indian Diet & Protein Tracker + Daily Usage Meters ---
    fun addProteinLog(entry: ProteinLogEntry) = viewModelScope.launch { studyStore.addProteinLog(entry) }
    fun deleteProteinLog(id: String) = viewModelScope.launch { studyStore.deleteProteinLog(id) }
    fun clearTodayProteinLogs() = viewModelScope.launch { studyStore.clearTodayProteinLogs() }
    fun setProteinTarget(grams: Int) = viewModelScope.launch { studyStore.setProteinTarget(grams) }
    fun setDailyMessBudget(amountInr: Int) = viewModelScope.launch { studyStore.setDailyMessBudget(amountInr) }
    fun recordAiExport() = viewModelScope.launch { studyStore.recordAiExport() }

    fun wipeAllDataDpdp() = viewModelScope.launch {
        studyStore.wipeStudyData()
        store.wipeAllData()
        _latestReply.value = ""
        _streamingReply.value = ""
    }

    override fun onCleared() {
        engine.release()
        super.onCleared()
    }
}
