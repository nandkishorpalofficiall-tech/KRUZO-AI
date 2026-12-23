package com.example

import com.example.firebase.CloudAssistantConstants
import com.example.firebase.RemoteAppConfig
import com.example.firebase.RemoteConfigConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteAppConfigTest {

    @Test
    fun defaults_areSafeAndComplete() {
        val def = RemoteAppConfig.DEFAULT
        assertTrue(def.cloudAiEnabled)
        assertTrue(def.voiceEnabled)
        assertFalse(def.billingEnabled)
        assertTrue(def.isFeatureUnlocked(hasActivePass = false))
        assertFalse(RemoteAppConfig(billingEnabled = true).isFeatureUnlocked(hasActivePass = false))
        assertTrue(RemoteAppConfig(billingEnabled = true).isFeatureUnlocked(hasActivePass = true))
        assertFalse(def.maintenanceMode)
        assertEquals(1, def.minAppVersionCode)
        assertEquals(50, def.dailyAiLimit)
        assertEquals("Kore", def.defaultVoice)
        assertEquals(CloudAssistantConstants.CLOUD_VOICES, def.availableVoices)
        assertFalse(RemoteConfigConstants.isVerifiedAdmin(null))
    }

    @Test
    fun isSafeHttpsUrl_blocksInsecureAndDangerousSchemes() {
        assertTrue(RemoteConfigConstants.isSafeHttpsUrl(""))
        assertTrue(RemoteConfigConstants.isSafeHttpsUrl("https://kruzo.example.com/privacy"))
        assertFalse(RemoteConfigConstants.isSafeHttpsUrl("http://kruzo.example.com/privacy"))
        assertFalse(RemoteConfigConstants.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(RemoteConfigConstants.isSafeHttpsUrl("intent://evil"))
        assertFalse(RemoteConfigConstants.isSafeHttpsUrl("file:///etc/passwd"))
        assertFalse(RemoteConfigConstants.isSafeHttpsUrl("https://bad url with spaces.com"))
    }

    @Test
    fun sanitized_clampsBoundsAndStripsInvalidVoicesAndUrls() {
        val dirty = RemoteAppConfig(
            welcomeTitle = "   ",
            privacyUrl = "http://not-https.example.com",
            termsUrl = "javascript:void(0)",
            availableVoices = listOf("FakeVoice", "Zephyr", "Zephyr"),
            defaultVoice = "Aoede",
            assistantInstructions = "too short",
            minAppVersionCode = -5,
            dailyAiLimit = 99999,
            maxPromptLength = 10
        ).sanitized()

        assertEquals(RemoteAppConfig.DEFAULT.welcomeTitle, dirty.welcomeTitle)
        assertEquals("", dirty.privacyUrl)
        assertEquals("", dirty.termsUrl)
        assertEquals(listOf("Zephyr"), dirty.availableVoices)
        assertEquals("Zephyr", dirty.defaultVoice)
        assertEquals(CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION, dirty.assistantInstructions)
        assertEquals(1, dirty.minAppVersionCode)
        assertEquals(RemoteConfigConstants.MAX_DAILY_LIMIT, dirty.dailyAiLimit)
        assertEquals(RemoteConfigConstants.MIN_PROMPT_LENGTH, dirty.maxPromptLength)
    }

    @Test
    fun toFirestoreMap_containsExactRuleKeysWithoutUpdatedAt() {
        val map = RemoteAppConfig.DEFAULT.toFirestoreMap("admin-uid-123")
        val expectedKeys = setOf(
            "welcomeTitle", "welcomeSubtitle", "announcementEnabled", "announcementBanner",
            "termsUrl", "privacyUrl", "availableVoices", "defaultVoice", "assistantInstructions",
            "cloudAiEnabled", "voiceEnabled", "creativeStudioEnabled", "neuralLensEnabled",
            "byokModeEnabled", "billingEnabled", "maintenanceMode", "maintenanceMessage", "minAppVersionCode",
            "dailyAiLimit", "maxPromptLength", "updatedBy"
        )
        assertEquals(expectedKeys, map.keys)
        assertEquals("admin-uid-123", map["updatedBy"])
    }
}
