package com.example.data

const val LIVE_SESSION_FALLBACK_REPLY =
    "I don't have that one saved offline yet. Start a live session and I'll answer it right away!"

const val OFFLINE_GREETING_REPLY =
    "Hey! I'm Kruzo. Ask me anything offline, or start a live session for more!"

data class VoicePackState(
    val isDownloading: Boolean = false,
    val cachedCount: Int = 0,
    val totalCount: Int = 0,
    val voiceName: String = "Fola",
    val toneLabel: String = "Phone Call",
    val statusMessage: String = ""
) {
    val isComplete: Boolean
        get() = totalCount > 0 && cachedCount >= totalCount

    val progress: Float
        get() = if (totalCount <= 0) 0f else (cachedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

/**
 * Curated list of everyday phrases, greetings, daily briefs, quiz feedback,
 * common offline answers, and the live-session fallback prompt pre-cached
 * in real Google AI Studio (Fola / Bodi / selected) audio for zero-internet playback.
 */
fun buildOfflineVoicePackPhrases(
    userName: String,
    voiceName: String,
    tone: VoiceTone
): List<String> {
    val cleanName = userName.trim().ifBlank { "friend" }
    val cleanVoice = voiceName.trim().ifBlank { "Fola" }
    return listOf(
        // Fallback prompts when a command is not saved offline
        LIVE_SESSION_FALLBACK_REPLY,
        "That needs a live connection. Start a live session whenever you're ready!",
        // Greetings & Voice Studio previews
        OFFLINE_GREETING_REPLY,
        "Hey $cleanName! I'm Kruzo. Ready to tackle today's plan?",
        "Hey $cleanName! I'm $cleanVoice. Ready to tackle today's plan?",
        "Hey $cleanName! It's $cleanVoice. Want to kick off today's plan? I've got you covered.",
        "Hey $cleanName, trying ${tone.label} mode. Sounds good?",
        "Good morning $cleanName! Ready to start fresh today?",
        "Good afternoon $cleanName! Let's keep the momentum going.",
        "Good evening $cleanName! Want to wrap up today's goals?",
        // Daily brief & study / quiz feedback
        "Done for today! Great job showing up.",
        "Your 25 minute lesson is ready. Let's go.",
        "Nice! You nailed that question.",
        "Close one! Take a breath and try the next one.",
        "Awesome streak! Keep going one day at a time.",
        // Top everyday offline answers
        "I'm Kruzo AI, your friendly assistant. I can help you study, plan, and stay focused.",
        "Aim for about two to three litres of water a day, more if it's hot or you're working out.",
        "Try the Pomodoro rhythm: 25 minutes of focus, then a 5 minute break.",
        "Take a deep breath in for 4 seconds, hold for 4, and breathe out slowly. You've got this."
    ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
