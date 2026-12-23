package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.KruzoConfig
import com.example.data.ProteinLogEntry
import com.example.data.StudyLanguage
import com.example.data.StudyState
import com.example.data.localizedCopy
import com.example.firebase.RemoteAppConfig
import com.example.ui.ExamVivaPrepScreen
import com.example.ui.HomeScreen
import com.example.ui.PricingUpgradeSheet
import com.example.ui.ProteinTrackerScreen
import com.example.ui.ReelScriptScreen
import com.example.ui.theme.KruzoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IndiaUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `localized copy adapts across english hinglish and hindi`() {
        assertEquals("Hello", localizedCopy(StudyLanguage.ENGLISH).greetingPrefix)
        assertEquals("Namaste", localizedCopy(StudyLanguage.HINGLISH).greetingPrefix)
        assertEquals("नमस्ते", localizedCopy(StudyLanguage.HINDI).greetingPrefix)
        assertTrue(localizedCopy(StudyLanguage.ENGLISH).starterPrompts.isNotEmpty())
        assertTrue(localizedCopy(StudyLanguage.HINDI).starterPrompts.isNotEmpty())
    }

    @Test
    fun `home screen renders language toggle quick launch modules usage meters and upgrade pill`() {
        var selectedLang = StudyLanguage.HINGLISH
        var upgradeClicked = false
        val navigated = mutableListOf<String>()

        composeRule.setContent {
            var study by mutableStateOf(StudyState(language = selectedLang, voiceSecondsUsedToday = 120, exportsUsedToday = 1, usageDateIso = StudyState().todayIso))
            KruzoTheme(darkTheme = true) {
                HomeScreen(
                    cfg = KruzoConfig(userName = "Aarav"),
                    study = study,
                    isListening = false,
                    isSpeaking = false,
                    isThinking = false,
                    live = false,
                    offline = false,
                    audioLevel = 0f,
                    reply = "",
                    noteCount = 0,
                    activeGoalCount = 0,
                    focusMinutes = 0,
                    remoteConfig = RemoteAppConfig(billingEnabled = true),
                    onMic = {},
                    onStopSpeak = {},
                    onSend = {},
                    onToggleVoiceGender = {},
                    onRevealSurprise = {},
                    onNav = { navigated.add(it) },
                    onSetLanguage = {
                        selectedLang = it
                        study = study.copy(language = it)
                    },
                    onOpenUpgrade = { upgradeClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Switch to Hindi and verify greeting updates
        composeRule.onNodeWithTag("lang_chip_HINDI").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(StudyLanguage.HINDI, selectedLang)
        composeRule.onNodeWithText("नमस्ते, Aarav").assertIsDisplayed()

        // Verify all 3 India quick-launch cards & usage meters
        composeRule.onNodeWithTag("card_exam_viva").performScrollTo().performClick()
        composeRule.onNodeWithTag("card_protein_tracker").performScrollTo().performClick()
        composeRule.onNodeWithTag("card_reel_script").performScrollTo().performClick()
        assertEquals(listOf("exam_viva", "protein_tracker", "reel_script"), navigated)

        composeRule.onNodeWithTag("home_usage_meters_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_upgrade_pill").performScrollTo().performClick()
        assertTrue(upgradeClicked)
    }

    @Test
    fun `home screen shows free beta badge and tracks usage meters when billingEnabled is false`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                HomeScreen(
                    cfg = KruzoConfig(userName = "Aarav"),
                    study = StudyState(language = StudyLanguage.ENGLISH, voiceSecondsUsedToday = 60, exportsUsedToday = 1, usageDateIso = StudyState().todayIso),
                    isListening = false,
                    isSpeaking = false,
                    isThinking = false,
                    live = false,
                    offline = false,
                    audioLevel = 0f,
                    reply = "",
                    noteCount = 0,
                    activeGoalCount = 0,
                    focusMinutes = 0,
                    remoteConfig = RemoteAppConfig(billingEnabled = false),
                    onMic = {},
                    onStopSpeak = {},
                    onSend = {},
                    onToggleVoiceGender = {},
                    onRevealSurprise = {},
                    onNav = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_free_beta_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Free Beta — All Unlocked").assertIsDisplayed()
        composeRule.onNodeWithTag("home_usage_meters_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Free Beta • Tracking").assertIsDisplayed()
    }

    @Test
    fun `exam viva prep switches to placements mode reveals answer and submits prompt`() {
        var solvedPrompt = ""
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                ExamVivaPrepScreen(
                    study = StudyState(language = StudyLanguage.HINGLISH),
                    onSolveInChat = { solvedPrompt = it },
                    onOpenUpgrade = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("viva_mode_INTERVIEW").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("viva_toggle_answer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("viva_solve_button").performScrollTo().performClick()
        assertTrue(solvedPrompt.contains("Placements", ignoreCase = true))
        assertTrue(solvedPrompt.contains("5-mark", ignoreCase = true))
    }

    @Test
    fun `protein tracker quick adds indian foods and updates daily total`() {
        composeRule.setContent {
            var study by mutableStateOf(StudyState(proteinTargetGrams = 100, dailyMessBudgetInr = 150))
            KruzoTheme(darkTheme = true) {
                ProteinTrackerScreen(
                    study = study,
                    onAddLog = { entry -> study = study.copy(proteinLogs = listOf(entry) + study.proteinLogs) },
                    onDeleteLog = { id -> study = study.copy(proteinLogs = study.proteinLogs.filterNot { it.id == id }) },
                    onUpdateTarget = { study = study.copy(proteinTargetGrams = it) },
                    onUpdateBudget = { study = study.copy(dailyMessBudgetInr = it) },
                    onAskCoach = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("food_add_soy").performScrollTo().performClick()
        composeRule.onNodeWithTag("food_add_eggs4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("protein_total_text").performScrollTo()
        composeRule.onNodeWithText("50g / 100g").assertIsDisplayed()
    }

    @Test
    fun `reel script engine generates 9 16 preview and records export on copy`() {
        var exports = 0
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                ReelScriptScreen(
                    study = StudyState(language = StudyLanguage.ENGLISH),
                    onPolishInChat = {},
                    onRecordExport = { exports++ },
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reel_style_MORAL").performClick()
        composeRule.onNodeWithTag("reel_script_preview").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reel_copy_button").performScrollTo().performClick()
        assertEquals(1, exports)
    }

    @Test
    fun `pricing upgrade sheet displays all three inr plans and upi preview framing`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                PricingUpgradeSheet(
                    study = StudyState(usageDateIso = StudyState().todayIso, voiceSecondsUsedToday = 90, exportsUsedToday = 2),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plan_card_free_tier").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹0").assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_daily_pass").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹5").assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_weekly_pass").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹30").assertIsDisplayed()
        composeRule.onNodeWithTag("pricing_continue_upi_button").performScrollTo().assertIsDisplayed()
    }
}
