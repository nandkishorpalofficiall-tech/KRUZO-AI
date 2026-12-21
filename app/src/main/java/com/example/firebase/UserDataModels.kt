package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

object CloudAssistantConstants {
    const val CONSENT_VERSION = "2026-12-22"
    const val DAILY_AI_LIMIT = 50
    const val AI_DISCLOSURE_TEXT =
        "You're talking to an AI. Your voice is processed by a third-party AI provider. AI answers can be wrong."
    const val VOICE_SYSTEM_INSTRUCTION =
        "You are a friendly voice assistant. Speak naturally like a real person on a phone call. Use short sentences and contractions, vary intonation, add small pauses. Never read out markdown, bullet points, emojis or symbols. Never sound robotic or formal."

    val CLOUD_VOICES: List<String> = listOf("Kore", "Puck", "Zephyr", "Charon", "Aoede")
    val AGE_BRACKETS: List<String> = listOf("13+", "18+")
    val SUPPORT_EMAIL_PLACEHOLDER = "[CONTACT_EMAIL]"
    val PRIVACY_POLICY_URL_PLACEHOLDER = "[PRIVACY_POLICY_URL]"
    val ACCOUNT_DELETION_URL_PLACEHOLDER = "[ACCOUNT_DELETION_URL]"
    val APP_NAME_PLACEHOLDER = "Kruzo AI"
    val REPORT_CATEGORIES: List<String> = listOf(
        "Harmful / Inappropriate AI",
        "Wrong AI Answer",
        "Voice or Audio",
        "Sign-in or Account",
        "Bug or Crash",
        "Other"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredVoice: String = "Kore",
    val saveHistoryEnabled: Boolean = false,
    val termsAccepted: Boolean = false,
    val voiceConsentAccepted: Boolean = false,
    val ageConfirmed: Boolean = false,
    val ageBracket: String = "18+",
    val consentVersion: String = CloudAssistantConstants.CONSENT_VERSION,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val hasCompleteConsent: Boolean
        get() = termsAccepted && voiceConsentAccepted && ageConfirmed
}

@Keep
@IgnoreExtraProperties
data class TranscriptItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val voiceUsed: String? = null,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyUsage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val count: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProblemReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val message: String = "",
    val appVersion: String = "",
    val status: String = "open",
    val createdAt: Timestamp? = null
)

sealed class CloudAiResult {
    data class Success(val text: String, val modelUsed: String) : CloudAiResult()
    data class LimitReached(val used: Long, val limit: Int) : CloudAiResult()
    data class Refused(val message: String) : CloudAiResult()
    data class Error(val message: String, val isOffline: Boolean = false) : CloudAiResult()
}

sealed class AccountUiState {
    data object Idle : AccountUiState()
    data object Loading : AccountUiState()
    data class Success(val message: String) : AccountUiState()
    data class Error(val message: String) : AccountUiState()
}
