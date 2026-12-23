package com.example

import android.app.Application
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.KruzoEngine
import com.example.data.KruzoConfig
import com.example.data.KruzoStore
import com.example.ui.ChatScreen
import com.example.ui.theme.KruzoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatVoiceAndKeyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `enter submits chat message while shift enter does not submit`() {
        val sentMessages = mutableListOf<String>()
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                ChatScreen(
                    messages = emptyList(),
                    cfg = KruzoConfig(),
                    offline = false,
                    isThinking = false,
                    streamingReply = "",
                    vaultLocked = false,
                    onRequestUnlock = {},
                    onLockVault = {},
                    onPickPersona = {},
                    onSend = { sentMessages.add(it) },
                    onSendPhoto = { _, _ -> },
                    onOpenPrompts = {},
                    onMic = {},
                    onSpeak = {},
                    onRegenerate = {},
                    onTogglePin = {},
                    onClear = {},
                    onEdit = { _, _ -> },
                    onDelete = {}
                )
            }
        }
        composeRule.waitForIdle()

        val input = composeRule.onNodeWithTag("chat_input")
        input.performClick()
        input.performTextInput("Hello Kruzo")

        // Shift+Enter must NOT submit and must insert a newline
        input.performKeyPress(
            ComposeKeyEvent(
                KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0, KeyEvent.META_SHIFT_ON)
            )
        )
        composeRule.waitForIdle()
        assertTrue(sentMessages.isEmpty())

        // Enter without Shift MUST submit the message including the newline inserted by Shift+Enter
        input.performTextInput("Line 2")
        input.performKeyPress(
            ComposeKeyEvent(
                KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0, 0)
            )
        )
        composeRule.waitForIdle()
        assertEquals(listOf("Hello Kruzo\nLine 2"), sentMessages)
    }

    @Test
    fun `mute chip toggles voice state and updates label`() {
        var muted by mutableStateOf(false)
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                ChatScreen(
                    messages = emptyList(),
                    cfg = KruzoConfig(),
                    offline = false,
                    isThinking = false,
                    streamingReply = "",
                    vaultLocked = false,
                    onRequestUnlock = {},
                    onLockVault = {},
                    onPickPersona = {},
                    onSend = {},
                    onSendPhoto = { _, _ -> },
                    onOpenPrompts = {},
                    onMic = {},
                    onSpeak = {},
                    onRegenerate = {},
                    onTogglePin = {},
                    onClear = {},
                    onEdit = { _, _ -> },
                    onDelete = {},
                    isVoiceMuted = muted,
                    onToggleMute = { muted = !muted }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Voice On").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_mute_button").performClick()
        composeRule.waitForIdle()
        assertTrue(muted)
        composeRule.onNodeWithText("Muted").assertIsDisplayed()
    }

    @Test
    fun `engine mute toggle prevents human voice playback`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val engine = KruzoEngine(app, KruzoStore(app))
        assertFalse(engine.isVoiceMuted.value)

        engine.toggleVoiceMute()
        assertTrue(engine.isVoiceMuted.value)

        engine.playHumanVoice("Namaste dost", KruzoConfig(forceOfflineMode = true))
        assertFalse(engine.isSpeaking.value)

        engine.setVoiceMuted(false)
        assertFalse(engine.isVoiceMuted.value)
    }
}
