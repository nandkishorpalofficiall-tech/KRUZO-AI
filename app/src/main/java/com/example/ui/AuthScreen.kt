package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.firebase.CloudAssistantConstants
import com.example.firebase.EmailOtpAuthHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay

/**
 * Email OTP-only login & consent screen.
 * No other sign-in options are shown or supported.
 *
 * Step 1: Enter email + accept required consents -> Send 6-digit OTP to email.
 * Step 2: Enter 6-digit OTP code -> Verify & Sign In (with resend cooldown & change email).
 */
@Composable
fun AuthScreen(
    existingSignedInUser: FirebaseUser?,
    isLoading: Boolean,
    errorMessage: String?,
    statusMessage: String? = null,
    otpSentToEmail: String? = null,
    resendCooldownSeconds: Int = 0,
    isDarkTheme: Boolean,
    welcomeTitle: String = "HELLO & WELCOME",
    welcomeSubtitle: String = "Sign in with your email OTP to chat with Kruzo AI, pick your voice, and manage your privacy.",
    availableVoices: List<String> = CloudAssistantConstants.CLOUD_VOICES,
    onSendEmailOtp: (email: String, ageBracket: String) -> Unit,
    onVerifyEmailOtp: (email: String, code: String, ageBracket: String) -> Unit,
    onChangeEmail: () -> Unit,
    onSaveConsentForCurrentUser: (ageBracket: String) -> Unit,
    onSignOutCurrentUser: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit
) {
    var emailInput by rememberSaveable { mutableStateOf(otpSentToEmail.orEmpty()) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var voiceConsentAccepted by rememberSaveable { mutableStateOf(false) }
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var ageBracket by rememberSaveable { mutableStateOf("18+") }
    var remainingCooldown by rememberSaveable(otpSentToEmail, resendCooldownSeconds) {
        mutableIntStateOf(resendCooldownSeconds.coerceAtLeast(0))
    }

    LaunchedEffect(otpSentToEmail) {
        if (!otpSentToEmail.isNullOrBlank()) {
            emailInput = otpSentToEmail
            otpCode = ""
            localError = null
        }
    }

    LaunchedEffect(remainingCooldown) {
        if (remainingCooldown > 0) {
            delay(1000L)
            remainingCooldown -= 1
        }
    }

    val isOtpStep = existingSignedInUser == null && !otpSentToEmail.isNullOrBlank()
    val allConsentsChecked = termsAccepted && voiceConsentAccepted && ageConfirmed
    val activeError = localError ?: errorMessage

    val cardBg = if (isDarkTheme) Color(0xFF15172B) else Color(0xFFFFFFFF)
    val cardText = if (isDarkTheme) Color(0xFFF3F5FF) else Color(0xFF1A1E36)
    val cardMuted = if (isDarkTheme) Color(0xFFB3BBD9) else Color(0xFF5A6282)
    val pillBg = if (isDarkTheme) Color(0xFF232746) else Color(0xFFE7EEF6)
    val accentBlue = if (isDarkTheme) Color(0xFF6AE2FF) else Color(0xFF4259C9)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = cardText,
        unfocusedTextColor = cardText,
        focusedBorderColor = accentBlue,
        unfocusedBorderColor = cardMuted.copy(alpha = 0.45f),
        focusedLabelColor = accentBlue,
        unfocusedLabelColor = cardMuted,
        cursorColor = accentBlue,
        focusedLeadingIconColor = accentBlue,
        unfocusedLeadingIconColor = cardMuted
    )

    fun submitEmailStep() {
        val normalized = EmailOtpAuthHelper.normalizeEmail(emailInput)
        if (!EmailOtpAuthHelper.isValidEmail(normalized)) {
            localError = "Enter a valid email address."
            return
        }
        if (!allConsentsChecked) {
            localError = "Check all 3 boxes above to continue."
            return
        }
        localError = null
        onSendEmailOtp(normalized, ageBracket)
    }

    fun submitOtpStep() {
        val targetEmail = otpSentToEmail ?: return
        val cleanCode = otpCode.trim()
        if (!EmailOtpAuthHelper.isValidOtpCode(cleanCode)) {
            localError = "Enter the 6-digit OTP code from your email."
            return
        }
        localError = null
        onVerifyEmailOtp(targetEmail, cleanCode, ageBracket)
    }

    val canSubmitPrimary = when {
        isLoading -> false
        existingSignedInUser != null -> allConsentsChecked
        isOtpStep -> otpCode.length == 6
        else -> allConsentsChecked && emailInput.isNotBlank()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StarryMountainBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .shadow(24.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
            ) {
                // Hero header banner featuring the glowing AI orb artwork
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(Color.Black)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_login_orb),
                        contentDescription = "Kruzo AI glowing voice orb",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 0.08f),
                                        0.48f to Color.Black.copy(alpha = 0.18f),
                                        0.82f to Color(0xFF140B2D).copy(alpha = 0.80f),
                                        1.0f to Color(0xFF140B2D).copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = welcomeTitle,
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = welcomeSubtitle,
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Card Body — Email OTP ONLY
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = when {
                            existingSignedInUser != null -> "CONSENT & SETUP"
                            isOtpStep -> "ENTER EMAIL OTP"
                            else -> "EMAIL OTP LOGIN"
                        },
                        color = cardText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(14.dp))

                    when {
                        existingSignedInUser != null -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(pillBg)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MarkEmailRead,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = existingSignedInUser.email ?: "Verified email account",
                                    color = cardText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1
                                )
                            }
                        }

                        isOtpStep -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pillBg)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MarkEmailRead,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Code sent to",
                                        color = cardMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        text = EmailOtpAuthHelper.maskEmail(otpSentToEmail.orEmpty()),
                                        color = cardText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        localError = null
                                        otpCode = ""
                                        onChangeEmail()
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("change_email_button")
                                ) {
                                    Text("Change", color = accentBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(6)
                                    otpCode = digits
                                    if (localError != null) localError = null
                                },
                                label = { Text("6-digit OTP code") },
                                placeholder = { Text("123456") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Pin,
                                        contentDescription = null
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { if (canSubmitPrimary) submitOtpStep() }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input")
                            )

                            if (!statusMessage.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentBlue,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        else -> {
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { raw ->
                                    emailInput = raw
                                    if (localError != null) localError = null
                                },
                                label = { Text("Email address") },
                                placeholder = { Text("you@example.com") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitEmailStep() }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_otp_input")
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(pillBg)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Voices: ${availableVoices.joinToString(", ")}",
                                    color = cardMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Show consent checklist on Step 1 and for existing signed-in users missing consent
                    if (!isOtpStep) {
                        Spacer(Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Age limit:",
                                style = MaterialTheme.typography.labelMedium,
                                color = cardMuted
                            )
                            CloudAssistantConstants.AGE_BRACKETS.forEach { bracket ->
                                FilterChip(
                                    selected = ageBracket == bracket,
                                    onClick = { ageBracket = bracket },
                                    label = { Text(bracket) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF4259C9),
                                        selectedLabelColor = Color.White,
                                        labelColor = cardText
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("age_chip_$bracket")
                                )
                            }
                        }

                        ConsentCheckRow(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            textColor = cardText,
                            testTag = "checkbox_terms"
                        ) {
                            Column {
                                Text(
                                    text = "I agree to the Terms of Service and Privacy Policy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cardText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Read Terms",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = Color(0xFF3E63DD),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(onClick = onOpenTermsOfService)
                                            .padding(vertical = 12.dp)
                                            .testTag("signup_terms_link")
                                    )
                                    Text(
                                        text = "Read Privacy",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = Color(0xFF3E63DD),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(onClick = onOpenPrivacyPolicy)
                                            .padding(vertical = 12.dp)
                                            .testTag("signup_privacy_link")
                                    )
                                }
                            }
                        }

                        ConsentCheckRow(
                            checked = voiceConsentAccepted,
                            onCheckedChange = { voiceConsentAccepted = it },
                            textColor = cardText,
                            testTag = "checkbox_voice_consent"
                        ) {
                            Text(
                                text = "I consent to voice processing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardText
                            )
                        }

                        ConsentCheckRow(
                            checked = ageConfirmed,
                            onCheckedChange = { ageConfirmed = it },
                            textColor = cardText,
                            testTag = "checkbox_age"
                        ) {
                            Text(
                                text = "I confirm I am $ageBracket years or older.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardText
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDarkTheme) Color(0xFF212645) else Color(0xFFEEF3FF))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF7DDFFF) else Color(0xFF3E63DD),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = CloudAssistantConstants.AI_DISCLOSURE_TEXT,
                                style = MaterialTheme.typography.labelSmall,
                                color = cardMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    if (!activeError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFEBEE))
                                .padding(10.dp)
                                .testTag("auth_error_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = activeError,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB71C1C)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    val ctaBrush = if (canSubmitPrimary) {
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF3B1B72),
                                Color(0xFF2956C4),
                                Color(0xFF1BB2EC)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF7E84A3),
                                Color(0xFF93A1BD)
                            )
                        )
                    }

                    val ctaLabel = when {
                        existingSignedInUser != null -> "ACCEPT & CONTINUE"
                        isOtpStep -> "VERIFY & SIGN IN"
                        else -> "SEND OTP TO EMAIL"
                    }

                    val ctaTag = when {
                        existingSignedInUser != null -> "save_consent_button"
                        isOtpStep -> "verify_otp_button"
                        else -> "send_otp_button"
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ctaBrush)
                            .clickable(enabled = !isLoading && (isOtpStep || allConsentsChecked)) {
                                when {
                                    existingSignedInUser != null -> onSaveConsentForCurrentUser(ageBracket)
                                    isOtpStep -> submitOtpStep()
                                    else -> submitEmailStep()
                                }
                            }
                            .testTag(ctaTag)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canSubmitPrimary) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = ctaLabel,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    if (isOtpStep) {
                        Spacer(Modifier.height(6.dp))
                        val canResend = !isLoading && remainingCooldown == 0
                        TextButton(
                            onClick = {
                                localError = null
                                onSendEmailOtp(otpSentToEmail.orEmpty(), ageBracket)
                            },
                            enabled = canResend,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("resend_otp_button")
                        ) {
                            Text(
                                text = if (remainingCooldown > 0) {
                                    "Resend OTP in ${remainingCooldown}s"
                                } else {
                                    "Resend OTP"
                                },
                                color = if (canResend) accentBlue else cardMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (existingSignedInUser != null) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = onSignOutCurrentUser,
                            enabled = !isLoading,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auth_sign_out_button")
                        ) {
                            Text("Sign out", color = cardMuted)
                        }
                    } else if (!allConsentsChecked && !isLoading) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Check all 3 boxes above to continue.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cardMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Sign in using your email OTP only. Codes expire in 5 minutes. Raw audio is never saved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("login_footer_privacy")
                ) {
                    Text(
                        text = "Privacy Policy",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = "•",
                    color = Color.White.copy(alpha = 0.5f)
                )
                TextButton(
                    onClick = onOpenTermsOfService,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("login_footer_terms")
                ) {
                    Text(
                        text = "Terms of Service",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    testTag: String,
    content: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = Color(0xFF4259C9),
                uncheckedColor = textColor.copy(alpha = 0.45f),
                checkmarkColor = Color.White
            ),
            modifier = Modifier.testTag(testTag)
        )
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

/**
 * Full-bleed night sky gradient, stars, shooting streaks, glowing cyan clouds,
 * and layered purple mountain silhouettes.
 */
@Composable
private fun StarryMountainBackdrop(modifier: Modifier = Modifier) {
    val stars = remember {
        listOf(
            0.08f to 0.14f, 0.18f to 0.08f, 0.28f to 0.22f, 0.72f to 0.10f,
            0.85f to 0.18f, 0.92f to 0.09f, 0.14f to 0.34f, 0.80f to 0.32f,
            0.35f to 0.05f, 0.62f to 0.07f, 0.05f to 0.27f, 0.95f to 0.25f
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF3E3D9E),
                    0.35f to Color(0xFF3E65C7),
                    0.56f to Color(0xFF28BEEF),
                    0.75f to Color(0xFF3B2F8C),
                    1.0f to Color(0xFF2A145A)
                )
            )
        )

        val streaks = listOf(
            Pair(Offset(w * 0.16f, h * 0.16f), Offset(w * 0.10f, h * 0.23f)),
            Pair(Offset(w * 0.88f, h * 0.14f), Offset(w * 0.82f, h * 0.21f)),
            Pair(Offset(w * 0.19f, h * 0.33f), Offset(w * 0.12f, h * 0.40f)),
            Pair(Offset(w * 0.96f, h * 0.37f), Offset(w * 0.91f, h * 0.42f))
        )
        streaks.forEach { (start, end) ->
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.65f)),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 4f, center = end)
        }

        stars.forEachIndexed { idx, (fx, fy) ->
            val r = if (idx % 3 == 0) 3.5f else 2.2f
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = r,
                center = Offset(w * fx, h * fy)
            )
        }

        val cloudColor = Color(0xFF36F2FF).copy(alpha = 0.75f)
        val cloudY = h * 0.60f
        listOf(
            0.05f to 0.09f, 0.14f to 0.11f, 0.23f to 0.08f,
            0.76f to 0.09f, 0.86f to 0.11f, 0.95f to 0.08f
        ).forEach { (fx, rFrac) ->
            drawCircle(
                color = cloudColor,
                radius = w * rFrac,
                center = Offset(w * fx, cloudY)
            )
        }

        val farRidge = Path().apply {
            moveTo(0f, h * 0.66f)
            cubicTo(w * 0.15f, h * 0.56f, w * 0.28f, h * 0.62f, w * 0.45f, h * 0.66f)
            cubicTo(w * 0.62f, h * 0.70f, w * 0.78f, h * 0.55f, w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = farRidge,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4769C9), Color(0xFF3942A4))
            )
        )

        val midRidge = Path().apply {
            moveTo(0f, h * 0.74f)
            cubicTo(w * 0.18f, h * 0.62f, w * 0.34f, h * 0.74f, w * 0.52f, h * 0.72f)
            cubicTo(w * 0.72f, h * 0.60f, w * 0.86f, h * 0.74f, w, h * 0.68f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = midRidge,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4A2E9C), Color(0xFF322379))
            )
        )

        val frontRidge = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.22f, h * 0.75f, w * 0.42f, h * 0.88f, w * 0.66f, h * 0.84f)
            cubicTo(w * 0.82f, h * 0.80f, w * 0.92f, h * 0.82f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontRidge,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF391C73), Color(0xFF281257))
            )
        )
    }
}
