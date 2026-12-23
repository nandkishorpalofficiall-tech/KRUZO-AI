package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Single source of truth for the verified admin email and safe remote-control defaults.
 * Actual write authorization is enforced server-side in firestore.rules, storage.rules,
 * and functions/index.js — this client check only controls UI visibility.
 */
object RemoteConfigConstants {
    const val ADMIN_EMAIL = "nandkishor.palofficiall@gmail.com"
    const val CONFIG_COLLECTION = "app_config"
    const val CONFIG_DOC_ID = "public"
    const val MAX_WELCOME_TITLE_LEN = 80
    const val MAX_WELCOME_SUBTITLE_LEN = 240
    const val MAX_BANNER_LEN = 300
    const val MAX_URL_LEN = 512
    const val MIN_INSTRUCTIONS_LEN = 20
    const val MAX_INSTRUCTIONS_LEN = 2000
    const val MAX_MAINTENANCE_MSG_LEN = 300
    const val MIN_DAILY_LIMIT = 1
    const val MAX_DAILY_LIMIT = 500
    const val MIN_PROMPT_LENGTH = 100
    const val MAX_PROMPT_LENGTH = 6000
    const val MIN_VERSION_CODE = 1
    const val MAX_VERSION_CODE = 100000

    fun isVerifiedAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email?.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }

    /** Only allow HTTPS links (or blank) to block http://, javascript:, intent:, and file: URIs. */
    fun isSafeHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        return trimmed.startsWith("https://") && trimmed.length in 10..MAX_URL_LEN && !trimmed.contains(' ')
    }
}

@Keep
@IgnoreExtraProperties
data class RemoteAppConfig(
    val welcomeTitle: String = "HELLO & WELCOME",
    val welcomeSubtitle: String = "Sign in to chat with Kruzo AI, pick your favorite voice, and control your privacy settings.",
    val announcementEnabled: Boolean = false,
    val announcementBanner: String = "",
    val termsUrl: String = "",
    val privacyUrl: String = "",
    val availableVoices: List<String> = CloudAssistantConstants.CLOUD_VOICES,
    val defaultVoice: String = "Kore",
    val assistantInstructions: String = CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION,
    val cloudAiEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val creativeStudioEnabled: Boolean = true,
    val neuralLensEnabled: Boolean = true,
    val byokModeEnabled: Boolean = true,
    val billingEnabled: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Kruzo AI is undergoing quick maintenance. Please check back shortly.",
    val minAppVersionCode: Int = 1,
    val dailyAiLimit: Int = CloudAssistantConstants.DAILY_AI_LIMIT,
    val maxPromptLength: Int = 4000,
    val updatedAt: Timestamp? = null,
    val updatedBy: String = ""
) {
    /**
     * Free-Now / Paid-Later entitlement hook.
     * When billingEnabled is false (Free Beta launch), all features stay unlocked.
     * When billingEnabled is true, pass the verified active pass state from billing/backend.
     */
    fun isFeatureUnlocked(hasActivePass: Boolean = false): Boolean = !billingEnabled || hasActivePass
    /** Normalizes any remotely loaded document against strict safe bounds. */
    fun sanitized(): RemoteAppConfig {
        val safeVoices = availableVoices
            .map { it.trim() }
            .filter { it in CloudAssistantConstants.CLOUD_VOICES }
            .distinct()
            .ifEmpty { CloudAssistantConstants.CLOUD_VOICES }
        val safeDefaultVoice = if (defaultVoice in safeVoices) defaultVoice else safeVoices.first()
        val safeTerms = termsUrl.trim().takeIf { RemoteConfigConstants.isSafeHttpsUrl(it) }.orEmpty()
        val safePrivacy = privacyUrl.trim().takeIf { RemoteConfigConstants.isSafeHttpsUrl(it) }.orEmpty()
        val safeInstructions = assistantInstructions.trim()
            .take(RemoteConfigConstants.MAX_INSTRUCTIONS_LEN)
            .takeIf { it.length >= RemoteConfigConstants.MIN_INSTRUCTIONS_LEN }
            ?: CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION

        return copy(
            welcomeTitle = welcomeTitle.trim().take(RemoteConfigConstants.MAX_WELCOME_TITLE_LEN)
                .ifBlank { DEFAULT.welcomeTitle },
            welcomeSubtitle = welcomeSubtitle.trim().take(RemoteConfigConstants.MAX_WELCOME_SUBTITLE_LEN)
                .ifBlank { DEFAULT.welcomeSubtitle },
            announcementBanner = announcementBanner.trim().take(RemoteConfigConstants.MAX_BANNER_LEN),
            termsUrl = safeTerms,
            privacyUrl = safePrivacy,
            availableVoices = safeVoices,
            defaultVoice = safeDefaultVoice,
            assistantInstructions = safeInstructions,
            maintenanceMessage = maintenanceMessage.trim()
                .take(RemoteConfigConstants.MAX_MAINTENANCE_MSG_LEN)
                .ifBlank { DEFAULT.maintenanceMessage },
            minAppVersionCode = minAppVersionCode.coerceIn(
                RemoteConfigConstants.MIN_VERSION_CODE,
                RemoteConfigConstants.MAX_VERSION_CODE
            ),
            dailyAiLimit = dailyAiLimit.coerceIn(
                RemoteConfigConstants.MIN_DAILY_LIMIT,
                RemoteConfigConstants.MAX_DAILY_LIMIT
            ),
            maxPromptLength = maxPromptLength.coerceIn(
                RemoteConfigConstants.MIN_PROMPT_LENGTH,
                RemoteConfigConstants.MAX_PROMPT_LENGTH
            )
        )
    }

    fun toFirestoreMap(adminUid: String): Map<String, Any> {
        val clean = sanitized()
        return mapOf(
            "welcomeTitle" to clean.welcomeTitle,
            "welcomeSubtitle" to clean.welcomeSubtitle,
            "announcementEnabled" to clean.announcementEnabled,
            "announcementBanner" to clean.announcementBanner,
            "termsUrl" to clean.termsUrl,
            "privacyUrl" to clean.privacyUrl,
            "availableVoices" to clean.availableVoices,
            "defaultVoice" to clean.defaultVoice,
            "assistantInstructions" to clean.assistantInstructions,
            "cloudAiEnabled" to clean.cloudAiEnabled,
            "voiceEnabled" to clean.voiceEnabled,
            "creativeStudioEnabled" to clean.creativeStudioEnabled,
            "neuralLensEnabled" to clean.neuralLensEnabled,
            "byokModeEnabled" to clean.byokModeEnabled,
            "billingEnabled" to clean.billingEnabled,
            "maintenanceMode" to clean.maintenanceMode,
            "maintenanceMessage" to clean.maintenanceMessage,
            "minAppVersionCode" to clean.minAppVersionCode,
            "dailyAiLimit" to clean.dailyAiLimit,
            "maxPromptLength" to clean.maxPromptLength,
            "updatedBy" to adminUid
        )
    }

    companion object {
        val DEFAULT = RemoteAppConfig()
    }
}

sealed class RemoteConfigStatus {
    data object Defaults : RemoteConfigStatus()
    data object Live : RemoteConfigStatus()
    data object CachedOffline : RemoteConfigStatus()
}
