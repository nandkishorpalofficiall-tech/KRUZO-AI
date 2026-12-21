package com.example.data

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.theme.AppFontStyle
import java.util.UUID

enum class KruzoPalette(
    val title: String,
    val primary: Color,
    val secondary: Color,
    val cardTint: Color,
    val defaultHue: Float
) {
    CRIMSON("Crimson Aura", Color(0xFFFF1E38), Color(0xFFFF6B8B), Color(0xFF1F0A11), 352f),
    CYBER("Cyber Cyan", Color(0xFF00E5FF), Color(0xFF5B6CFF), Color(0xFF071B26), 190f),
    VIOLET("Midnight Violet", Color(0xFFB44CFF), Color(0xFFFF3CAC), Color(0xFF190B26), 275f),
    GOLD("Solar Gold", Color(0xFFFFB300), Color(0xFFFF5722), Color(0xFF211606), 38f),
    EMERALD("Emerald Neon", Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFF061E14), 148f)
}

enum class KruzoPersona(
    val title: String,
    val shortLabel: String,
    val description: String,
    val defaultPrompt: String
) {
    ASSISTANT(
        title = "Friendly Voice",
        shortLabel = "Assistant",
        description = "Warm, casual phone-call tone with short sentences.",
        defaultPrompt = "You are Kruzo AI, a friendly voice assistant talking to {name}. $PHONE_CALL_VOICE_STYLE"
    ),
    CODER(
        title = "Coding Partner",
        shortLabel = "Coder",
        description = "Clean architecture, debugging, and crisp code examples.",
        defaultPrompt = "You are Kruzo AI in Coding Partner mode for {name}. Give accurate, idiomatic, production-ready code explanations with concise steps and edge-case notes."
    ),
    STUDY_COACH(
        title = "Study Coach",
        shortLabel = "Coach",
        description = "Clear explanations, analogies, and quick quiz prompts.",
        defaultPrompt = "You are Kruzo AI in Study Coach mode for {name}. Break concepts down clearly using simple analogies, key takeaways, and end with one quick check-in question."
    ),
    CREATIVE(
        title = "Creative Writer",
        shortLabel = "Creative",
        description = "Punchy copy, brainstorms, stories, and fresh angles.",
        defaultPrompt = "You are Kruzo AI in Creative mode for {name}. Offer bold, original ideas, vivid wording, and crisp options without fluff."
    ),
    CUSTOM(
        title = "Custom Prompt",
        shortLabel = "Custom",
        description = "Define your own exact instructions and tone.",
        defaultPrompt = "You are Kruzo AI, a helpful personal assistant for {name}."
    )
}

enum class AiProvider(
    val label: String,
    val shortName: String,
    val defaultModel: String,
    val baseUrl: String,
    val keyHint: String,
    val presetModels: List<String>,
    val supportsVision: Boolean
) {
    GEMINI(
        label = "Google Gemini",
        shortName = "Gemini",
        defaultModel = "gemini-3.8-flash",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta",
        keyHint = "AIza...",
        presetModels = listOf("gemini-3.8-flash", "gemini-2.5-flash", "gemini-2.5-pro"),
        supportsVision = true
    ),
    OPENAI(
        label = "OpenAI",
        shortName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        baseUrl = "https://api.openai.com/v1/chat/completions",
        keyHint = "sk-...",
        presetModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini"),
        supportsVision = true
    ),
    GROQ(
        label = "Groq (Ultra Fast)",
        shortName = "Groq",
        defaultModel = "llama-3.3-70b-versatile",
        baseUrl = "https://api.groq.com/openai/v1/chat/completions",
        keyHint = "gsk_...",
        presetModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant"),
        supportsVision = false
    ),
    OPENROUTER(
        label = "OpenRouter",
        shortName = "OpenRouter",
        defaultModel = "google/gemini-2.5-flash",
        baseUrl = "https://openrouter.ai/api/v1/chat/completions",
        keyHint = "sk-or-...",
        presetModels = listOf("google/gemini-2.5-flash", "openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet"),
        supportsVision = true
    ),
    CUSTOM(
        label = "Custom OpenAI-Compatible",
        shortName = "Custom",
        defaultModel = "default",
        baseUrl = "",
        keyHint = "Bearer token / API key",
        presetModels = emptyList(),
        supportsVision = true
    )
}

enum class OrbType(val displayName: String) {
    CLASSIC("Classic"),
    ENERGY("Energy"),
    NEON("Neon")
}

enum class VoiceGender(val label: String, val defaultGeminiVoice: String, val pitchBias: Float) {
    FEMALE("Female", "Fola", 1.04f),
    MALE("Male", "Bodi", 0.88f)
}

enum class VoiceType(
    val geminiName: String,
    val label: String,
    val vibe: String,
    val gender: VoiceGender,
    val pitchOffset: Float,
    val rateMultiplier: Float
) {
    FOLA("Fola", "Fola", "Friendly & clear", VoiceGender.FEMALE, 0.00f, 1.00f),
    AOEDE("Aoede", "Aoede", "Warm & expressive", VoiceGender.FEMALE, -0.015f, 0.96f),
    KORE("Kore", "Kore", "Soft & calm", VoiceGender.FEMALE, -0.03f, 0.93f),
    ZEPHYR("Zephyr", "Zephyr", "Bright & breezy", VoiceGender.FEMALE, 0.01f, 1.01f),
    BODI("Bodi", "Bodi", "Warm tutor", VoiceGender.MALE, -0.01f, 0.97f),
    PUCK("Puck", "Puck", "Upbeat & casual", VoiceGender.MALE, 0.02f, 1.03f),
    CHARON("Charon", "Charon", "Deep & smooth", VoiceGender.MALE, -0.055f, 0.92f),
    FENRIR("Fenrir", "Fenrir", "Bold & confident", VoiceGender.MALE, -0.035f, 0.98f);

    companion object {
        fun forGender(gender: VoiceGender): List<VoiceType> = entries.filter { it.gender == gender }

        fun fromGeminiName(name: String?, fallbackGender: VoiceGender = VoiceGender.FEMALE): VoiceType {
            val cleaned = name?.trim().orEmpty()
            return entries.firstOrNull { it.geminiName.equals(cleaned, ignoreCase = true) }
                ?: if (fallbackGender == VoiceGender.MALE) BODI else FOLA
        }
    }
}

enum class VoiceTone(
    val label: String,
    val subtitle: String,
    val ttsCue: String,
    val pitchOffset: Float,
    val rateMultiplier: Float,
    val pauseMultiplier: Float
) {
    PHONE_CALL(
        label = "Phone Call",
        subtitle = "Natural, casual, contractions",
        ttsCue = "friendly person on a casual phone call with natural contractions and varied intonation",
        pitchOffset = 0.0f,
        rateMultiplier = 1.00f,
        pauseMultiplier = 1.00f
    ),
    WARM(
        label = "Warm & Cozy",
        subtitle = "Soft, gentle, relaxing",
        ttsCue = "warm, gentle, cozy friend speaking softly with a relaxed smile and smooth cadence",
        pitchOffset = -0.025f,
        rateMultiplier = 0.94f,
        pauseMultiplier = 1.18f
    ),
    COACH(
        label = "Study Coach",
        subtitle = "Clear, patient, encouraging",
        ttsCue = "patient, encouraging tutor explaining things warmly and clearly with short pauses",
        pitchOffset = -0.01f,
        rateMultiplier = 0.95f,
        pauseMultiplier = 1.12f
    ),
    LIVELY(
        label = "Energetic",
        subtitle = "Bright, upbeat, friendly",
        ttsCue = "upbeat, cheerful friend speaking brightly with lively, expressive intonation",
        pitchOffset = 0.02f,
        rateMultiplier = 1.04f,
        pauseMultiplier = 0.88f
    ),
    CALM(
        label = "Slow & Calm",
        subtitle = "Soothing, unhurried, peaceful",
        ttsCue = "calm, soothing voice speaking slowly and peacefully with gentle breathing pauses",
        pitchOffset = -0.035f,
        rateMultiplier = 0.88f,
        pauseMultiplier = 1.35f
    )
}

/**
 * Calibrates pitch so voice type, warmth, and style blend smoothly without ever
 * sounding squeaky, hollow, or robotic.
 */
fun computeWarmPitch(
    userPitch: Float,
    warmth: Float,
    gender: VoiceGender,
    voiceType: VoiceType,
    tone: VoiceTone,
    matchedNativeGender: Boolean
): Float {
    val safePitch = userPitch.coerceIn(0.88f, 1.12f)
    val safeWarmth = warmth.coerceIn(0f, 1f)
    // Higher warmth subtly deepens resonance (-0.045f at 100% vs +0.02f at 0% bright)
    val warmthOffset = (0.5f - safeWarmth) * 0.06f
    val raw = safePitch + warmthOffset + voiceType.pitchOffset + tone.pitchOffset
    return if (matchedNativeGender) {
        raw.coerceIn(0.86f, 1.12f)
    } else {
        val shifted = when (gender) {
            VoiceGender.FEMALE -> raw * 1.03f
            VoiceGender.MALE -> raw * 0.89f
        }
        when (gender) {
            VoiceGender.FEMALE -> shifted.coerceIn(0.94f, 1.15f)
            VoiceGender.MALE -> shifted.coerceIn(0.80f, 0.96f)
        }
    }
}

fun computeWarmRate(
    userRate: Float,
    warmth: Float,
    voiceType: VoiceType,
    tone: VoiceTone
): Float {
    val safeWarmth = warmth.coerceIn(0f, 1f)
    // Warm voices feel calmer; bright voices feel slightly snappier.
    val warmthTempo = 1.0f - ((safeWarmth - 0.5f) * 0.08f)
    return (userRate * 0.96f * warmthTempo * voiceType.rateMultiplier * tone.rateMultiplier)
        .coerceIn(0.68f, 1.38f)
}

fun computePauseMultiplier(warmth: Float, tone: VoiceTone): Float {
    val safeWarmth = warmth.coerceIn(0f, 1f)
    val warmthPause = 0.92f + (safeWarmth * 0.22f)
    return (tone.pauseMultiplier * warmthPause).coerceIn(0.8f, 1.55f)
}

enum class OverlayStyle(val label: String, val shortLabel: String) {
    ORB("Glowing Orb", "Orb"),
    PET("Cute Pet", "Pet"),
    NAME("My Name", "Name")
}

data class KruzoConfig(
    val userName: String = "Commander",
    val palette: KruzoPalette = KruzoPalette.CRIMSON,
    val persona: KruzoPersona = KruzoPersona.ASSISTANT,
    val customSystemPrompt: String = "",
    val provider: AiProvider = AiProvider.GEMINI,
    val apiKeys: Map<AiProvider, String> = emptyMap(),
    val modelNames: Map<AiProvider, String> = emptyMap(),
    val customEndpoint: String = "",
    val useGeminiLiveVoice: Boolean = true,
    val geminiLiveModel: String = "models/gemini-4-live",
    val geminiVoiceName: String = "Fola",
    val streamingEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val orbType: OrbType = OrbType.CLASSIC,
    val orbSize: Float = 0.90f,
    val orbHue: Float = 352f,
    val auraBorderMode: Boolean = false,
    val hapticFeedback: Boolean = true,
    val overlayEnabled: Boolean = false,
    val forceOfflineMode: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val ttsRate: Float = 0.96f,
    val ttsPitch: Float = 1.0f,
    val voiceWarmth: Float = 0.65f,
    val voiceTone: VoiceTone = VoiceTone.PHONE_CALL,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val overlayStyle: OverlayStyle = OverlayStyle.PET,
    val homeCompanionStyle: OverlayStyle = OverlayStyle.PET,
    val bottomBarStyle: OverlayStyle = OverlayStyle.PET,
    val overlayCustomName: String = "",
    val fontStyle: AppFontStyle = AppFontStyle.INSTAGRAM
) {
    val activeApiKey: String
        get() = apiKeys[provider].orEmpty().trim()

    val activeModel: String
        get() = modelNames[provider]?.trim()?.ifEmpty { provider.defaultModel } ?: provider.defaultModel

    val hasAnyActiveKey: Boolean
        get() = activeApiKey.isNotBlank()

    val displayOverlayName: String
        get() = overlayCustomName.trim()
            .ifBlank { userName.trim() }
            .ifBlank { "Kruzo" }
            .take(16)

    val resolvedSystemPrompt: String
        get() {
            val base = if (persona == KruzoPersona.CUSTOM && customSystemPrompt.isNotBlank()) {
                customSystemPrompt.trim()
            } else {
                persona.defaultPrompt
            }
            return base.replace("{name}", userName.ifBlank { "user" })
        }

    val resolvedVoiceSystemPrompt: String
        get() {
            val base = resolvedSystemPrompt
            return if (base.contains("like a real person on a phone call", ignoreCase = true)) {
                base
            } else {
                "$base\n$PHONE_CALL_VOICE_STYLE"
            }
        }
}

const val PHONE_CALL_VOICE_STYLE =
    "You are a friendly voice assistant. Speak naturally, like a real person on a phone call. " +
        "Use short sentences and contractions. Add small pauses and vary your intonation. " +
        "Never read out markdown, bullet points, emojis or symbols. Don't sound formal or like a news reader."

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val tag: String,
    val time: String = formatCurrentTime(),
    val isPinned: Boolean = false
)

data class OfflineNote(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val time: String = formatCurrentTime()
)

sealed class ConnectionTestState {
    data object Idle : ConnectionTestState()
    data object Testing : ConnectionTestState()
    data class Success(val latencyMs: Long, val detail: String) : ConnectionTestState()
    data class Error(val message: String) : ConnectionTestState()
}

fun formatCurrentTime(): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

fun buildChatExportMarkdown(messages: List<ChatMessage>, cfg: KruzoConfig): String {
    val sb = StringBuilder()
    val stamp = SimpleDateFormat("yyyy-MM-dd h:mm a", Locale.getDefault()).format(Date())
    sb.append("# Kruzo AI Conversation\n")
    sb.append("Exported: ").append(stamp).append("  \n")
    sb.append("Persona: ").append(cfg.persona.title).append("  \n")
    sb.append("Provider: ").append(cfg.provider.shortName).append(" (").append(cfg.activeModel).append(")\n\n---\n\n")
    messages.forEach { msg ->
        val speaker = if (msg.isUser) cfg.userName else "Kruzo AI (${msg.tag})"
        sb.append("**").append(speaker).append("** • ").append(msg.time).append("\n\n")
        sb.append(msg.text).append("\n\n---\n\n")
    }
    return sb.toString()
}

enum class PromptCategory(val label: String) {
    DAILY("Daily"),
    CODING("Coding"),
    WRITING("Writing"),
    STUDY("Study"),
    PRODUCTIVITY("Focus"),
    CUSTOM("Custom")
}

data class PromptTemplate(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: PromptCategory,
    val body: String,
    val isFavorite: Boolean = false,
    val isBuiltIn: Boolean = false
)

val defaultPromptTemplates: List<PromptTemplate> = listOf(
    PromptTemplate(
        id = "tpl_summarize",
        title = "TL;DR Summary",
        category = PromptCategory.PRODUCTIVITY,
        body = "Summarize this in 5 crisp bullet points and highlight the single most important takeaway:\n\n{topic}",
        isBuiltIn = true,
        isFavorite = true
    ),
    PromptTemplate(
        id = "tpl_day_plan",
        title = "Build My Day Plan",
        category = PromptCategory.DAILY,
        body = "Create a realistic time-blocked schedule for {name} focused on: {topic}. Include short breaks and top 3 priorities.",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_debug_code",
        title = "Debug & Fix Code",
        category = PromptCategory.CODING,
        body = "Find the root cause of this bug, explain it clearly, and provide a clean fixed version:\n\n{topic}",
        isBuiltIn = true,
        isFavorite = true
    ),
    PromptTemplate(
        id = "tpl_explain_simple",
        title = "Explain Like I'm 12",
        category = PromptCategory.STUDY,
        body = "Explain {topic} using a simple real-world analogy, 3 key points, and 1 quick quiz question for me.",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_polish_email",
        title = "Polish Message",
        category = PromptCategory.WRITING,
        body = "Rewrite this message to sound confident, concise, and natural while keeping the original meaning:\n\n{topic}",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_translate",
        title = "Smart Translate",
        category = PromptCategory.DAILY,
        body = "Translate this naturally (not word-for-word) and note any nuance or tone difference:\n\n{topic}",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_flashcards",
        title = "5 Flashcards",
        category = PromptCategory.STUDY,
        body = "Generate 5 concise Q&A flashcards to master {topic}.",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_code_review",
        title = "Code Review Checklist",
        category = PromptCategory.CODING,
        body = "Review this code for bugs, security risks, readability, and performance improvements:\n\n{topic}",
        isBuiltIn = true
    ),
    PromptTemplate(
        id = "tpl_pareto_plan",
        title = "80/20 Goal Plan",
        category = PromptCategory.PRODUCTIVITY,
        body = "Apply the 80/20 rule to my goal: {topic}. Give me the top 3 high-leverage actions that drive 80% of results, and what I should ignore for now.",
        isBuiltIn = true,
        isFavorite = true
    ),
    PromptTemplate(
        id = "tpl_premortem",
        title = "Pre-Mortem Check",
        category = PromptCategory.PRODUCTIVITY,
        body = "Imagine I failed at {topic} 30 days from now. List the 4 likeliest failure reasons and one concrete guardrail to prevent each.",
        isBuiltIn = true
    )
)

fun resolvePromptTemplate(template: String, topic: String, userName: String): String {
    return template
        .replace("{name}", userName.ifBlank { "user" })
        .replace("{topic}", topic.trim().ifBlank { "this topic" })
}

data class FocusStats(
    val completedSessions: Int = 0,
    val totalMinutes: Int = 0,
    val lastSessionDate: String = ""
)

object OfflineSmartTools {
    fun convertUnit(raw: String): String? {
        val p = raw.trim().lowercase(Locale.getDefault())
        val regex = Regex("(-?\\d+(?:\\.\\d+)?)\\s*(km|kilometers?|mi|miles?|kg|kilograms?|lb|lbs|pounds?|c|celsius|f|fahrenheit|cm|in|inches?|m|meters?|ft|feet|l|liters?|gal|gallons?|hours?|hrs?|min|minutes?)\\s+(?:to|in)\\s+(km|kilometers?|mi|miles?|kg|kilograms?|lb|lbs|pounds?|c|celsius|f|fahrenheit|cm|in|inches?|m|meters?|ft|feet|l|liters?|gal|gallons?|hours?|hrs?|min|minutes?)")
        val match = regex.find(p) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(match.groupValues[2])
        val to = normalizeUnit(match.groupValues[3])
        if (from == to) return "$value $from is $value $to."

        val result: Double = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value / 0.621371
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "c" to "f" -> value * 9.0 / 5.0 + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            "cm" to "in" -> value / 2.54
            "in" to "cm" -> value * 2.54
            "m" to "ft" -> value * 3.28084
            "ft" to "m" -> value / 3.28084
            "l" to "gal" -> value * 0.264172
            "gal" to "l" -> value / 0.264172
            "hr" to "min" -> value * 60.0
            "min" to "hr" -> value / 60.0
            else -> return null
        }
        val formatted = String.format(Locale.US, "%.2f", result).trimEnd('0').trimEnd('.')
        return "${formatClean(value)} $from = $formatted $to."
    }

    private fun normalizeUnit(u: String): String = when {
        u == "km" || u.startsWith("kilometer") -> "km"
        u == "mi" || u.startsWith("mile") -> "mi"
        u == "kg" || u.startsWith("kilogram") -> "kg"
        u == "lb" || u == "lbs" || u.startsWith("pound") -> "lb"
        u == "c" || u.startsWith("celsius") -> "c"
        u == "f" || u.startsWith("fahrenheit") -> "f"
        u == "cm" -> "cm"
        u == "in" || u.startsWith("inch") -> "in"
        u == "m" || u.startsWith("meter") -> "m"
        u == "ft" || u == "feet" -> "ft"
        u == "l" || u.startsWith("liter") -> "l"
        u == "gal" || u.startsWith("gallon") -> "gal"
        u == "hr" || u.startsWith("hour") -> "hr"
        u == "min" || u.startsWith("minute") -> "min"
        else -> u
    }

    fun calculateTip(raw: String): String? {
        val p = raw.trim().lowercase(Locale.getDefault())
        val m = Regex("tip\\s+(?:on\\s+)?\\$?(\\d+(?:\\.\\d+)?)\\s*(?:at|@)?\\s*(\\d+(?:\\.\\d+)?)?\\s*%?").find(p)
            ?: return null
        val bill = m.groupValues[1].toDoubleOrNull() ?: return null
        val pct = m.groupValues[2].toDoubleOrNull() ?: 15.0
        val tip = bill * (pct / 100.0)
        val total = bill + tip
        return "For ${formatClean(bill)} at ${formatClean(pct)}% tip: tip is ${String.format(Locale.US, "%.2f", tip)}, total is ${String.format(Locale.US, "%.2f", total)}."
    }

    fun countWords(raw: String): String? {
        val m = Regex("^count\\s+words\\s+(?:in\\s+)?(.+)", RegexOption.IGNORE_CASE).find(raw.trim())
            ?: return null
        val content = m.groupValues[1].trim()
        val words = content.split(Regex("\\s+")).count { it.isNotBlank() }
        return "$words words, ${content.length} characters."
    }

    private fun formatClean(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
}

enum class GoalCategory(val label: String) {
    CAREER("Career"),
    STUDY("Study"),
    FITNESS("Fitness"),
    BUILD("Build"),
    FINANCE("Finance"),
    PERSONAL("Life")
}

data class GoalMilestone(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false
)

data class GoalItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: GoalCategory = GoalCategory.PERSONAL,
    val targetDate: String = "",
    val milestones: List<GoalMilestone> = emptyList(),
    val createdAt: String = formatCurrentTime()
) {
    val progress: Float
        get() = if (milestones.isEmpty()) 0f
        else milestones.count { it.isDone }.toFloat() / milestones.size.toFloat()

    val isCompleted: Boolean
        get() = milestones.isNotEmpty() && milestones.all { it.isDone }

    val nextMilestone: GoalMilestone?
        get() = milestones.firstOrNull { !it.isDone }
}

data class HabitItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val completedDates: Set<String> = emptySet()
) {
    fun isDoneOn(isoDate: String): Boolean = isoDate in completedDates

    fun currentStreak(todayIso: String, recentDaysDesc: List<String>): Int {
        var streak = 0
        for ((index, day) in recentDaysDesc.withIndex()) {
            if (day in completedDates) {
                streak++
            } else if (index == 0 && day == todayIso) {
                // Allow streak to stay alive until today ends
                continue
            } else {
                break
            }
        }
        return streak
    }
}

fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun lastNDatesIso(days: Int = 7): List<String> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = java.util.Calendar.getInstance()
    return List(days) { offset ->
        val c = cal.clone() as java.util.Calendar
        c.add(java.util.Calendar.DAY_OF_YEAR, -(days - 1 - offset))
        fmt.format(c.time)
    }
}

fun parseGoalMilestonesFromText(raw: String): List<GoalMilestone> {
    return raw.lines()
        .map { line ->
            line.trim()
                .replace(Regex("^([\\-•*]|\\d+[.)])\\s*"), "")
                .replace(Regex("^\\[\\s?]\\s*"), "")
                .trim()
        }
        .filter { it.length in 3..120 }
        .distinct()
        .take(7)
        .map { GoalMilestone(title = it) }
}

fun offlineGoalBreakdown(goalTitle: String, category: GoalCategory): List<GoalMilestone> {
    val short = goalTitle.trim().take(50)
    val templates = when (category) {
        GoalCategory.STUDY -> listOf(
            "List the core topics needed for $short",
            "Gather 1-2 high-signal notes or practice sources",
            "Complete one focused 25-minute study sprint",
            "Write 5 quick self-test questions from memory",
            "Review weak spots and schedule tomorrow's pass"
        )
        GoalCategory.BUILD -> listOf(
            "Write the 1-sentence outcome for $short",
            "Sketch the minimum viable first version",
            "Build the single core working piece first",
            "Test edge cases and fix the top friction point",
            "Ship or save a shareable checkpoint today"
        )
        GoalCategory.FITNESS -> listOf(
            "Pick a realistic 20-minute baseline session for $short",
            "Set a daily cue and prep gear ahead of time",
            "Complete your first full session and log how it felt",
            "Hit 3 consistent sessions this week",
            "Increase intensity slightly after one full week"
        )
        GoalCategory.FINANCE -> listOf(
            "Record the exact target number for $short",
            "Audit recurring expenses or leaks today",
            "Pick one concrete weekly saving or earning lever",
            "Automate or calendar a weekly money check-in",
            "Review progress after 14 days and adjust"
        )
        else -> listOf(
            "Define what 'done' looks like for $short",
            "Break the first hurdle into a 15-minute starter task",
            "Block uninterrupted focus time on today's schedule",
            "Finish the first visible milestone and celebrate momentum",
            "Review progress and set the next single priority"
        )
    }
    return templates.map { GoalMilestone(title = it) }
}
