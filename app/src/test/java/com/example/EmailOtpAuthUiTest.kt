package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.firebase.EmailOtpAuthHelper
import com.example.legal.PrivacyPolicyContent
import com.example.legal.TermsOfServiceContent
import com.example.ui.AuthScreen
import com.example.ui.ForceUpdateScreen
import com.example.ui.LegalDocumentScreen
import com.example.ui.MaintenanceModeScreen
import com.example.ui.theme.KruzoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmailOtpAuthUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `email and otp helper validation works accurately`() {
        assertTrue(EmailOtpAuthHelper.isValidEmail("User@Example.COM "))
        assertFalse(EmailOtpAuthHelper.isValidEmail("not-an-email"))
        assertFalse(EmailOtpAuthHelper.isValidEmail("a@b"))
        assertFalse(EmailOtpAuthHelper.isValidEmail(""))

        assertTrue(EmailOtpAuthHelper.isValidOtpCode("482910"))
        assertFalse(EmailOtpAuthHelper.isValidOtpCode("48291"))
        assertFalse(EmailOtpAuthHelper.isValidOtpCode("48291a"))
        assertFalse(EmailOtpAuthHelper.isValidOtpCode(""))

        assertEquals("na***@gmail.com", EmailOtpAuthHelper.maskEmail("Nandkishor@Gmail.com"))
        assertEquals("a***@x.com", EmailOtpAuthHelper.maskEmail("ab@x.com"))

        // Always falls back to DEFAULT_EMAIL_OTP_BASE_URL for blank, legacy, non-HTTPS, space, or '?' values
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("")
        )
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("UNCONFIGURED")
        )
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("https://asia-southeast1-gen-lang-client-0676848431.cloudfunctions.net/")
        )
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("http://insecure.example.com")
        )
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("https://example.com?foo=bar")
        )
        assertEquals(
            EmailOtpAuthHelper.DEFAULT_EMAIL_OTP_BASE_URL,
            EmailOtpAuthHelper.resolveBaseUrl("https://bad host.example.com")
        )
        assertEquals(
            "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev",
            EmailOtpAuthHelper.resolveBaseUrl("  \"https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev///\"  ")
        )
        assertEquals(
            "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev",
            EmailOtpAuthHelper.resolveBaseUrl("https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev/send-otp/")
        )
        assertEquals(
            "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev/send-otp",
            EmailOtpAuthHelper.buildEndpointUrl("https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev///", "/send-otp")
        )
        assertEquals(
            "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev/verify-otp",
            EmailOtpAuthHelper.buildEndpointUrl("https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev/", "verify-otp")
        )
        assertEquals(
            "HTTPS://kruzo-otp-worker.nandkishor-palofficiall.workers.dev",
            EmailOtpAuthHelper.resolveBaseUrl("  'HTTPS://kruzo-otp-worker.nandkishor-palofficiall.workers.dev//'  ")
        )
        assertEquals(
            "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev/tts",
            EmailOtpAuthHelper.buildEndpointUrl("https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev///", "/tts")
        )
    }

    @Test
    fun `login screen shows only email otp and zero google login options`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                AuthScreen(
                    existingSignedInUser = null,
                    isLoading = false,
                    errorMessage = null,
                    isDarkTheme = true,
                    onSendEmailOtp = { _, _ -> },
                    onVerifyEmailOtp = { _, _, _ -> },
                    onChangeEmail = {},
                    onSaveConsentForCurrentUser = {},
                    onOpenPrivacyPolicy = {},
                    onOpenTermsOfService = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("email_otp_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_otp_button").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("google_sign_in_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("GOOGLE", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("password", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
    }

    @Test
    fun `full email otp user flow validates email verifies code and supports change email`() {
        var sentEmail: String? = null
        var sentBracket: String? = null
        var verifiedEmail: String? = null
        var verifiedCode: String? = null
        var verifiedBracket: String? = null

        var otpEmailState by mutableStateOf<String?>(null)
        var statusMsg by mutableStateOf<String?>(null)
        var cooldown by mutableIntStateOf(0)

        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                AuthScreen(
                    existingSignedInUser = null,
                    isLoading = false,
                    errorMessage = null,
                    statusMessage = statusMsg,
                    otpSentToEmail = otpEmailState,
                    resendCooldownSeconds = cooldown,
                    isDarkTheme = true,
                    onSendEmailOtp = { email, bracket ->
                        sentEmail = email
                        sentBracket = bracket
                        otpEmailState = email
                        cooldown = 60
                        statusMsg = "OTP sent! Check your inbox and spam folder."
                    },
                    onVerifyEmailOtp = { email, code, bracket ->
                        verifiedEmail = email
                        verifiedCode = code
                        verifiedBracket = bracket
                    },
                    onChangeEmail = {
                        otpEmailState = null
                        cooldown = 0
                        statusMsg = null
                    },
                    onSaveConsentForCurrentUser = {},
                    onOpenPrivacyPolicy = {},
                    onOpenTermsOfService = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Check all 3 consents, enter invalid email, tap Send OTP -> blocked with error banner
        composeRule.onNodeWithTag("checkbox_terms").performScrollTo().performClick()
        composeRule.onNodeWithTag("checkbox_voice_consent").performScrollTo().performClick()
        composeRule.onNodeWithTag("checkbox_age").performScrollTo().performClick()
        composeRule.onNodeWithTag("email_otp_input").performScrollTo().performTextInput("bad-email")
        composeRule.onNodeWithTag("send_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNull(sentEmail)
        composeRule.onNodeWithTag("auth_error_banner").assertIsDisplayed()

        // 2. Replace with valid email and tap Send OTP -> advances to Step 2
        composeRule.onNodeWithTag("email_otp_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("email_otp_input").performTextInput("Tester@Example.com")
        composeRule.onNodeWithTag("send_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("tester@example.com", sentEmail)
        assertEquals("18+", sentBracket)
        composeRule.onNodeWithText("te***@example.com").assertIsDisplayed()
        composeRule.onNodeWithTag("otp_code_input").assertIsDisplayed()
        composeRule.onNodeWithText("Resend OTP in 60s").assertIsDisplayed()

        // 3. Short OTP fails validation
        composeRule.onNodeWithTag("otp_code_input").performTextInput("123")
        composeRule.onNodeWithTag("verify_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNull(verifiedCode)
        composeRule.onNodeWithTag("auth_error_banner").assertIsDisplayed()

        // 4. Non-digit characters are filtered; completes 6-digit OTP and fires verify callback
        composeRule.onNodeWithTag("otp_code_input").performTextInput("a4b5c6")
        composeRule.onNodeWithTag("verify_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("tester@example.com", verifiedEmail)
        assertEquals("123456", verifiedCode)
        assertEquals("18+", verifiedBracket)

        // 5. Change email returns cleanly to Step 1
        composeRule.onNodeWithTag("change_email_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_otp_input").assertIsDisplayed()
    }

    @Test
    fun `privacy policy screen renders updated email otp copy in light theme`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = false) {
                LegalDocumentScreen(
                    document = PrivacyPolicyContent.document,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Privacy Policy", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            PrivacyPolicyContent.document.sections.any { sec ->
                sec.paragraphs.any { it.contains("Email OTP", ignoreCase = true) }
            }
        )
    }

    @Test
    fun `terms of service screen renders cleanly in dark theme`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                LegalDocumentScreen(
                    document = TermsOfServiceContent.document,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Terms of Service", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `maintenance mode screen renders cleanly`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                MaintenanceModeScreen(
                    message = "Scheduled upgrade in progress.",
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Scheduled upgrade in progress.").assertIsDisplayed()
    }

    @Test
    fun `force update screen renders cleanly`() {
        composeRule.setContent {
            KruzoTheme(darkTheme = true) {
                ForceUpdateScreen(
                    minVersionCode = 5,
                    currentVersionCode = 1,
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Update Required", substring = true, ignoreCase = true).assertIsDisplayed()
    }
}
