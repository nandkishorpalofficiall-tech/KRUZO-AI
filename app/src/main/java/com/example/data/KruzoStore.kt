package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppFontStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.prefsStore by preferencesDataStore("kruzo_settings_v2")
private val Context.chatStore by preferencesDataStore("kruzo_chat_v2")

class KruzoStore(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PALETTE = stringPreferencesKey("palette")
        val PERSONA = stringPreferencesKey("persona")
        val CUSTOM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val PROVIDER = stringPreferencesKey("provider")
        val CUSTOM_URL = stringPreferencesKey("custom_url")
        val LIVE = booleanPreferencesKey("gemini_live")
        val LIVE_MODEL = stringPreferencesKey("gemini_live_model")
        val VOICE = stringPreferencesKey("voice")
        val STREAMING = booleanPreferencesKey("streaming_enabled")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val ORB_TYPE = stringPreferencesKey("orb_type")
        val ORB_SIZE = floatPreferencesKey("orb_size")
        val ORB_HUE = floatPreferencesKey("orb_hue")
        val BORDER = booleanPreferencesKey("border")
        val HAPTIC = booleanPreferencesKey("haptic")
        val OVERLAY = booleanPreferencesKey("overlay")
        val OFFLINE = booleanPreferencesKey("offline")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val VOICE_WARMTH = floatPreferencesKey("voice_warmth")
        val VOICE_TONE = stringPreferencesKey("voice_tone")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val OVERLAY_STYLE = stringPreferencesKey("overlay_style")
        val HOME_COMPANION_STYLE = stringPreferencesKey("home_companion_style")
        val BOTTOM_BAR_STYLE = stringPreferencesKey("bottom_bar_style")
        val OVERLAY_CUSTOM_NAME = stringPreferencesKey("overlay_custom_name")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val CHAT = stringPreferencesKey("chat_json")
        val NOTES = stringPreferencesKey("notes_json")
        val CUSTOM_PROMPTS = stringPreferencesKey("custom_prompts_json")
        val FAVORITE_PROMPT_IDS = stringPreferencesKey("favorite_prompt_ids_json")
        val FOCUS_STATS = stringPreferencesKey("focus_stats_json")
        val GOALS = stringPreferencesKey("goals_json")
        val HABITS = stringPreferencesKey("habits_json")

        fun keyFor(provider: AiProvider) = stringPreferencesKey("enc_key_${provider.name.lowercase()}")
        fun modelFor(provider: AiProvider) = stringPreferencesKey("model_${provider.name.lowercase()}")
    }

    val configFlow: Flow<KruzoConfig> = context.prefsStore.data.map { p ->
        val pal = runCatching { KruzoPalette.valueOf(p[Keys.PALETTE] ?: "CRIMSON") }
            .getOrDefault(KruzoPalette.CRIMSON)
        val persona = runCatching { KruzoPersona.valueOf(p[Keys.PERSONA] ?: "ASSISTANT") }
            .getOrDefault(KruzoPersona.ASSISTANT)
        val prov = runCatching { AiProvider.valueOf(p[Keys.PROVIDER] ?: "GEMINI") }
            .getOrDefault(AiProvider.GEMINI)
        val keysMap = AiProvider.entries.associateWith { entry ->
            SecureKeyCipher.decrypt(p[Keys.keyFor(entry)].orEmpty())
        }
        val modelsMap = AiProvider.entries.associateWith { entry ->
            p[Keys.modelFor(entry)].orEmpty().ifBlank { entry.defaultModel }
        }
        KruzoConfig(
            userName = p[Keys.USER_NAME].orEmpty().ifBlank { "Commander" },
            palette = pal,
            persona = persona,
            customSystemPrompt = p[Keys.CUSTOM_PROMPT].orEmpty(),
            provider = prov,
            apiKeys = keysMap,
            modelNames = modelsMap,
            customEndpoint = p[Keys.CUSTOM_URL].orEmpty(),
            useGeminiLiveVoice = p[Keys.LIVE] ?: true,
            geminiLiveModel = p[Keys.LIVE_MODEL].orEmpty().ifBlank { "models/gemini-4-live" },
            geminiVoiceName = p[Keys.VOICE].orEmpty().ifBlank { "Fola" },
            streamingEnabled = p[Keys.STREAMING] ?: true,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
            orbType = runCatching { OrbType.valueOf(p[Keys.ORB_TYPE] ?: "CLASSIC") }
                .getOrDefault(OrbType.CLASSIC),
            orbSize = (p[Keys.ORB_SIZE] ?: 0.90f).coerceIn(0.6f, 1.15f),
            orbHue = (p[Keys.ORB_HUE] ?: pal.defaultHue).coerceIn(0f, 360f),
            auraBorderMode = p[Keys.BORDER] ?: false,
            hapticFeedback = p[Keys.HAPTIC] ?: true,
            overlayEnabled = p[Keys.OVERLAY] ?: false,
            forceOfflineMode = p[Keys.OFFLINE] ?: false,
            autoSpeakReplies = p[Keys.AUTO_SPEAK] ?: true,
            ttsRate = (p[Keys.TTS_RATE] ?: 0.96f).coerceIn(0.72f, 1.35f),
            ttsPitch = (p[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.86f, 1.14f),
            voiceWarmth = (p[Keys.VOICE_WARMTH] ?: 0.65f).coerceIn(0f, 1f),
            voiceTone = runCatching { VoiceTone.valueOf(p[Keys.VOICE_TONE] ?: "PHONE_CALL") }
                .getOrDefault(VoiceTone.PHONE_CALL),
            voiceGender = runCatching { VoiceGender.valueOf(p[Keys.VOICE_GENDER] ?: "FEMALE") }
                .getOrDefault(VoiceGender.FEMALE),
            overlayStyle = runCatching { OverlayStyle.valueOf(p[Keys.OVERLAY_STYLE] ?: "PET") }
                .getOrDefault(OverlayStyle.PET),
            homeCompanionStyle = runCatching { OverlayStyle.valueOf(p[Keys.HOME_COMPANION_STYLE] ?: "PET") }
                .getOrDefault(OverlayStyle.PET),
            bottomBarStyle = runCatching { OverlayStyle.valueOf(p[Keys.BOTTOM_BAR_STYLE] ?: "PET") }
                .getOrDefault(OverlayStyle.PET),
            overlayCustomName = p[Keys.OVERLAY_CUSTOM_NAME].orEmpty(),
            fontStyle = runCatching { AppFontStyle.valueOf(p[Keys.FONT_STYLE] ?: "INSTAGRAM") }
                .getOrDefault(AppFontStyle.INSTAGRAM)
        )
    }

    val messagesFlow: Flow<List<ChatMessage>> = context.chatStore.data.map { p ->
        runCatching {
            val arr = JSONArray(p[Keys.CHAT] ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatMessage(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    isUser = o.optBoolean("u"),
                    text = o.optString("t"),
                    tag = o.optString("tag"),
                    time = o.optString("tm"),
                    isPinned = o.optBoolean("pin", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    val notesFlow: Flow<List<OfflineNote>> = context.chatStore.data.map { p ->
        runCatching {
            val arr = JSONArray(p[Keys.NOTES] ?: "[]")
            List(arr.length()) { i ->
                val item = arr.get(i)
                if (item is JSONObject) {
                    OfflineNote(
                        id = item.optString("id", UUID.randomUUID().toString()),
                        text = item.optString("t"),
                        time = item.optString("tm")
                    )
                } else {
                    OfflineNote(text = item.toString())
                }
            }
        }.getOrDefault(emptyList())
    }

    val promptTemplatesFlow: Flow<List<PromptTemplate>> = context.chatStore.data.map { p ->
        val favIds = runCatching {
            val arr = JSONArray(p[Keys.FAVORITE_PROMPT_IDS] ?: "[]")
            buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
        }.getOrDefault(emptySet())

        val custom = runCatching {
            val arr = JSONArray(p[Keys.CUSTOM_PROMPTS] ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val cat = runCatching {
                    PromptCategory.valueOf(o.optString("cat", "CUSTOM"))
                }.getOrDefault(PromptCategory.CUSTOM)
                val id = o.optString("id", UUID.randomUUID().toString())
                PromptTemplate(
                    id = id,
                    title = o.optString("title"),
                    category = cat,
                    body = o.optString("body"),
                    isFavorite = o.optBoolean("fav", false) || id in favIds,
                    isBuiltIn = false
                )
            }
        }.getOrDefault(emptyList())

        val builtIns = defaultPromptTemplates.map { tpl ->
            if (p[Keys.FAVORITE_PROMPT_IDS] != null) tpl.copy(isFavorite = tpl.id in favIds)
            else tpl
        }
        custom + builtIns
    }

    val focusStatsFlow: Flow<FocusStats> = context.chatStore.data.map { p ->
        runCatching {
            val o = JSONObject(p[Keys.FOCUS_STATS] ?: "{}")
            FocusStats(
                completedSessions = o.optInt("sessions", 0),
                totalMinutes = o.optInt("minutes", 0),
                lastSessionDate = o.optString("lastDate", "")
            )
        }.getOrDefault(FocusStats())
    }

    val goalsFlow: Flow<List<GoalItem>> = context.chatStore.data.map { p ->
        runCatching {
            val arr = JSONArray(p[Keys.GOALS] ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val cat = runCatching {
                    GoalCategory.valueOf(o.optString("cat", "PERSONAL"))
                }.getOrDefault(GoalCategory.PERSONAL)
                val msArr = o.optJSONArray("milestones") ?: JSONArray()
                val milestones = List(msArr.length()) { j ->
                    val mo = msArr.getJSONObject(j)
                    GoalMilestone(
                        id = mo.optString("id", UUID.randomUUID().toString()),
                        title = mo.optString("t"),
                        isDone = mo.optBoolean("d", false)
                    )
                }
                GoalItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    category = cat,
                    targetDate = o.optString("target", ""),
                    milestones = milestones,
                    createdAt = o.optString("created", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    val habitsFlow: Flow<List<HabitItem>> = context.chatStore.data.map { p ->
        runCatching {
            val arr = JSONArray(p[Keys.HABITS] ?: "[]")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val datesArr = o.optJSONArray("dates") ?: JSONArray()
                val dates = buildSet {
                    for (j in 0 until datesArr.length()) {
                        val d = datesArr.optString(j)
                        if (d.isNotBlank()) add(d)
                    }
                }
                HabitItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title"),
                    completedDates = dates
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun setUserName(name: String) {
        context.prefsStore.edit {
            it[Keys.USER_NAME] = name.trim().ifBlank { "Commander" }.take(28)
        }
    }

    suspend fun setPalette(pal: KruzoPalette) {
        context.prefsStore.edit {
            it[Keys.PALETTE] = pal.name
            it[Keys.ORB_HUE] = pal.defaultHue
        }
    }

    suspend fun setPersona(persona: KruzoPersona, customPrompt: String? = null) {
        context.prefsStore.edit {
            it[Keys.PERSONA] = persona.name
            if (customPrompt != null) {
                it[Keys.CUSTOM_PROMPT] = customPrompt.trim().take(1200)
            }
        }
    }

    suspend fun saveOrb(type: OrbType, size: Float, hue: Float, border: Boolean) {
        context.prefsStore.edit {
            it[Keys.ORB_TYPE] = type.name
            it[Keys.ORB_SIZE] = size.coerceIn(0.6f, 1.15f)
            it[Keys.ORB_HUE] = hue.coerceIn(0f, 360f)
            it[Keys.BORDER] = border
        }
    }

    suspend fun saveApiConfig(
        provider: AiProvider,
        apiKey: String,
        model: String,
        customUrl: String,
        useLive: Boolean,
        liveModel: String,
        voice: String
    ) {
        context.prefsStore.edit {
            it[Keys.PROVIDER] = provider.name
            it[Keys.keyFor(provider)] = SecureKeyCipher.encrypt(apiKey)
            it[Keys.modelFor(provider)] = model.trim().ifEmpty { provider.defaultModel }
            it[Keys.CUSTOM_URL] = customUrl.trim()
            it[Keys.LIVE] = useLive
            it[Keys.LIVE_MODEL] = liveModel.trim().ifEmpty { "models/gemini-4-live" }
            it[Keys.VOICE] = voice
        }
    }

    suspend fun clearProviderKey(provider: AiProvider) {
        context.prefsStore.edit { it.remove(Keys.keyFor(provider)) }
    }

    suspend fun setToggle(name: String, value: Boolean) {
        context.prefsStore.edit {
            when (name) {
                "haptic" -> it[Keys.HAPTIC] = value
                "overlay" -> it[Keys.OVERLAY] = value
                "offline" -> it[Keys.OFFLINE] = value
                "border" -> it[Keys.BORDER] = value
                "streaming" -> it[Keys.STREAMING] = value
                "biometric" -> it[Keys.BIOMETRIC_LOCK] = value
                "auto_speak" -> it[Keys.AUTO_SPEAK] = value
            }
        }
    }

    suspend fun saveVoiceTuning(
        rate: Float,
        pitch: Float,
        autoSpeak: Boolean,
        gender: VoiceGender? = null,
        voiceName: String? = null,
        warmth: Float = 0.65f,
        tone: VoiceTone = VoiceTone.PHONE_CALL
    ) {
        context.prefsStore.edit {
            it[Keys.TTS_RATE] = rate.coerceIn(0.72f, 1.35f)
            it[Keys.TTS_PITCH] = pitch.coerceIn(0.86f, 1.14f)
            it[Keys.VOICE_WARMTH] = warmth.coerceIn(0f, 1f)
            it[Keys.VOICE_TONE] = tone.name
            it[Keys.AUTO_SPEAK] = autoSpeak
            if (gender != null) {
                it[Keys.VOICE_GENDER] = gender.name
                val resolvedVoice = voiceName?.takeIf { v -> v.isNotBlank() } ?: gender.defaultGeminiVoice
                it[Keys.VOICE] = resolvedVoice
            } else if (!voiceName.isNullOrBlank()) {
                it[Keys.VOICE] = voiceName
            }
        }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        context.prefsStore.edit {
            it[Keys.VOICE_GENDER] = gender.name
            it[Keys.VOICE] = gender.defaultGeminiVoice
        }
    }

    suspend fun setOverlayStyle(style: OverlayStyle) {
        context.prefsStore.edit {
            it[Keys.OVERLAY_STYLE] = style.name
        }
    }

    suspend fun setHomeCompanionStyle(style: OverlayStyle) {
        context.prefsStore.edit {
            it[Keys.HOME_COMPANION_STYLE] = style.name
        }
    }

    suspend fun setBottomBarStyle(style: OverlayStyle) {
        context.prefsStore.edit {
            it[Keys.BOTTOM_BAR_STYLE] = style.name
        }
    }

    suspend fun setAllCompanionStyles(style: OverlayStyle) {
        context.prefsStore.edit {
            it[Keys.HOME_COMPANION_STYLE] = style.name
            it[Keys.BOTTOM_BAR_STYLE] = style.name
            it[Keys.OVERLAY_STYLE] = style.name
        }
    }

    suspend fun setOverlayCustomName(name: String) {
        context.prefsStore.edit {
            it[Keys.OVERLAY_CUSTOM_NAME] = name.trim().take(16)
        }
    }

    suspend fun setFontStyle(style: AppFontStyle) {
        context.prefsStore.edit {
            it[Keys.FONT_STYLE] = style.name
        }
    }

    suspend fun addMessage(isUser: Boolean, text: String, tag: String): String {
        val newId = UUID.randomUUID().toString()
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CHAT] ?: "[]") }.getOrDefault(JSONArray())
            arr.put(JSONObject().apply {
                put("id", newId)
                put("u", isUser)
                put("t", text)
                put("tag", tag)
                put("tm", formatCurrentTime())
            })
            val out = JSONArray()
            val start = (arr.length() - 120).coerceAtLeast(0)
            for (i in start until arr.length()) out.put(arr.get(i))
            p[Keys.CHAT] = out.toString()
        }
        return newId
    }

    suspend fun deleteMessage(id: String) {
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CHAT] ?: "[]") }.getOrDefault(JSONArray())
            val out = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("id") != id) out.put(o)
            }
            p[Keys.CHAT] = out.toString()
        }
    }

    suspend fun editMessage(id: String, newText: String) {
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CHAT] ?: "[]") }.getOrDefault(JSONArray())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("id") == id) o.put("t", newText)
            }
            p[Keys.CHAT] = arr.toString()
        }
    }

    suspend fun togglePinMessage(id: String) {
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CHAT] ?: "[]") }.getOrDefault(JSONArray())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("id") == id) {
                    o.put("pin", !o.optBoolean("pin", false))
                }
            }
            p[Keys.CHAT] = arr.toString()
        }
    }

    suspend fun clearChat() {
        context.chatStore.edit { it[Keys.CHAT] = "[]" }
    }

    suspend fun saveNote(note: String) {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.NOTES] ?: "[]") }.getOrDefault(JSONArray())
            arr.put(JSONObject().apply {
                put("id", UUID.randomUUID().toString())
                put("t", trimmed)
                put("tm", formatCurrentTime())
            })
            p[Keys.NOTES] = arr.toString()
        }
    }

    suspend fun deleteNote(id: String) {
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.NOTES] ?: "[]") }.getOrDefault(JSONArray())
            val out = JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                if (obj != null && obj.optString("id") != id) out.put(obj)
            }
            p[Keys.NOTES] = out.toString()
        }
    }

    suspend fun updateNote(id: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.NOTES] ?: "[]") }.getOrDefault(JSONArray())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                if (obj != null && obj.optString("id") == id) {
                    obj.put("t", cleaned)
                }
            }
            p[Keys.NOTES] = arr.toString()
        }
    }

    suspend fun getNotes(): List<OfflineNote> = notesFlow.first()

    suspend fun clearNotes() {
        context.chatStore.edit { it[Keys.NOTES] = "[]" }
    }

    suspend fun savePromptTemplate(title: String, category: PromptCategory, body: String, existingId: String? = null) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CUSTOM_PROMPTS] ?: "[]") }.getOrDefault(JSONArray())
            var updated = false
            if (existingId != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == existingId) {
                        o.put("title", cleanTitle)
                        o.put("cat", category.name)
                        o.put("body", cleanBody)
                        updated = true
                    }
                }
            }
            if (!updated) {
                arr.put(JSONObject().apply {
                    put("id", existingId ?: UUID.randomUUID().toString())
                    put("title", cleanTitle)
                    put("cat", category.name)
                    put("body", cleanBody)
                    put("fav", false)
                })
            }
            p[Keys.CUSTOM_PROMPTS] = arr.toString()
        }
    }

    suspend fun deletePromptTemplate(id: String) {
        context.chatStore.edit { p ->
            val arr = runCatching { JSONArray(p[Keys.CUSTOM_PROMPTS] ?: "[]") }.getOrDefault(JSONArray())
            val out = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("id") != id) out.put(o)
            }
            p[Keys.CUSTOM_PROMPTS] = out.toString()
        }
    }

    suspend fun toggleFavoritePrompt(id: String, isBuiltIn: Boolean) {
        context.chatStore.edit { p ->
            if (isBuiltIn) {
                val currentFavs = if (p[Keys.FAVORITE_PROMPT_IDS] != null) {
                    runCatching {
                        val arr = JSONArray(p[Keys.FAVORITE_PROMPT_IDS] ?: "[]")
                        buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
                    }.getOrDefault(emptySet())
                } else {
                    defaultPromptTemplates.filter { it.isFavorite }.map { it.id }.toSet()
                }
                val updated = if (id in currentFavs) currentFavs - id else currentFavs + id
                p[Keys.FAVORITE_PROMPT_IDS] = JSONArray(updated.toList()).toString()
            } else {
                val arr = runCatching { JSONArray(p[Keys.CUSTOM_PROMPTS] ?: "[]") }.getOrDefault(JSONArray())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("id") == id) {
                        o.put("fav", !o.optBoolean("fav", false))
                    }
                }
                p[Keys.CUSTOM_PROMPTS] = arr.toString()
            }
        }
    }

    suspend fun recordFocusSession(minutes: Int) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        context.chatStore.edit { p ->
            val o = runCatching { JSONObject(p[Keys.FOCUS_STATS] ?: "{}") }.getOrDefault(JSONObject())
            val sessions = o.optInt("sessions", 0) + 1
            val totalMins = o.optInt("minutes", 0) + minutes.coerceAtLeast(1)
            p[Keys.FOCUS_STATS] = JSONObject().apply {
                put("sessions", sessions)
                put("minutes", totalMins)
                put("lastDate", today)
            }.toString()
        }
    }

    suspend fun getFocusStats(): FocusStats = focusStatsFlow.first()

    suspend fun getGoals(): List<GoalItem> = goalsFlow.first()

    suspend fun getHabits(): List<HabitItem> = habitsFlow.first()

    suspend fun saveGoal(goal: GoalItem) {
        context.chatStore.edit { p ->
            val current = decodeGoals(p[Keys.GOALS]).toMutableList()
            val idx = current.indexOfFirst { it.id == goal.id }
            if (idx >= 0) current[idx] = goal else current.add(0, goal)
            p[Keys.GOALS] = encodeGoals(current)
        }
    }

    suspend fun deleteGoal(id: String) {
        context.chatStore.edit { p ->
            val filtered = decodeGoals(p[Keys.GOALS]).filterNot { it.id == id }
            p[Keys.GOALS] = encodeGoals(filtered)
        }
    }

    suspend fun toggleMilestone(goalId: String, milestoneId: String) {
        context.chatStore.edit { p ->
            val updated = decodeGoals(p[Keys.GOALS]).map { g ->
                if (g.id == goalId) {
                    g.copy(milestones = g.milestones.map { m ->
                        if (m.id == milestoneId) m.copy(isDone = !m.isDone) else m
                    })
                } else g
            }
            p[Keys.GOALS] = encodeGoals(updated)
        }
    }

    suspend fun addMilestone(goalId: String, title: String) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        context.chatStore.edit { p ->
            val updated = decodeGoals(p[Keys.GOALS]).map { g ->
                if (g.id == goalId) g.copy(milestones = g.milestones + GoalMilestone(title = cleaned)) else g
            }
            p[Keys.GOALS] = encodeGoals(updated)
        }
    }

    suspend fun replaceMilestones(goalId: String, milestones: List<GoalMilestone>) {
        context.chatStore.edit { p ->
            val updated = decodeGoals(p[Keys.GOALS]).map { g ->
                if (g.id == goalId) g.copy(milestones = milestones) else g
            }
            p[Keys.GOALS] = encodeGoals(updated)
        }
    }

    suspend fun deleteMilestone(goalId: String, milestoneId: String) {
        context.chatStore.edit { p ->
            val updated = decodeGoals(p[Keys.GOALS]).map { g ->
                if (g.id == goalId) g.copy(milestones = g.milestones.filterNot { it.id == milestoneId }) else g
            }
            p[Keys.GOALS] = encodeGoals(updated)
        }
    }

    suspend fun addHabit(title: String) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        context.chatStore.edit { p ->
            val current = decodeHabits(p[Keys.HABITS]).toMutableList()
            current.add(0, HabitItem(title = cleaned))
            p[Keys.HABITS] = encodeHabits(current)
        }
    }

    suspend fun toggleHabitDate(habitId: String, isoDate: String) {
        context.chatStore.edit { p ->
            val updated = decodeHabits(p[Keys.HABITS]).map { h ->
                if (h.id == habitId) {
                    val next = if (isoDate in h.completedDates) h.completedDates - isoDate else h.completedDates + isoDate
                    h.copy(completedDates = next)
                } else h
            }
            p[Keys.HABITS] = encodeHabits(updated)
        }
    }

    suspend fun deleteHabit(habitId: String) {
        context.chatStore.edit { p ->
            val filtered = decodeHabits(p[Keys.HABITS]).filterNot { it.id == habitId }
            p[Keys.HABITS] = encodeHabits(filtered)
        }
    }

    private fun decodeGoals(raw: String?): List<GoalItem> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val cat = runCatching { GoalCategory.valueOf(o.optString("cat", "PERSONAL")) }
                .getOrDefault(GoalCategory.PERSONAL)
            val msArr = o.optJSONArray("milestones") ?: JSONArray()
            val milestones = List(msArr.length()) { j ->
                val mo = msArr.getJSONObject(j)
                GoalMilestone(
                    id = mo.optString("id", UUID.randomUUID().toString()),
                    title = mo.optString("t"),
                    isDone = mo.optBoolean("d", false)
                )
            }
            GoalItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                title = o.optString("title"),
                category = cat,
                targetDate = o.optString("target", ""),
                milestones = milestones,
                createdAt = o.optString("created", "")
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeGoals(goals: List<GoalItem>): String {
        val arr = JSONArray()
        goals.forEach { g ->
            val msArr = JSONArray()
            g.milestones.forEach { m ->
                msArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("t", m.title)
                    put("d", m.isDone)
                })
            }
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("cat", g.category.name)
                put("target", g.targetDate)
                put("created", g.createdAt)
                put("milestones", msArr)
            })
        }
        return arr.toString()
    }

    private fun decodeHabits(raw: String?): List<HabitItem> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val datesArr = o.optJSONArray("dates") ?: JSONArray()
            val dates = buildSet {
                for (j in 0 until datesArr.length()) {
                    val d = datesArr.optString(j)
                    if (d.isNotBlank()) add(d)
                }
            }
            HabitItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                title = o.optString("title"),
                completedDates = dates
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeHabits(habits: List<HabitItem>): String {
        val arr = JSONArray()
        habits.forEach { h ->
            val dates = JSONArray()
            h.completedDates.sorted().takeLast(60).forEach { dates.put(it) }
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("dates", dates)
            })
        }
        return arr.toString()
    }

    suspend fun wipeAllData() {
        context.prefsStore.edit { it.clear() }
        context.chatStore.edit { it.clear() }
    }
}
