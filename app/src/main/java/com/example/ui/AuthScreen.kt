package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.firebase.CloudAssistantConstants
import com.google.firebase.auth.FirebaseUser

/**
 * Starry night mountain gradient login & consent screen inspired by the attached design.
 * Cleanly supports both light and dark surface contrast, required consents, age confirmation,
 * AI disclosure, Google Sign-In via Credential Manager, and legal document links.
 */
@Composable
fun AuthScreen(
    existingSignedInUser: FirebaseUser?,
    isLoading: Boolean,
    errorMessage: String?,
    isDarkTheme: Boolean,
    welcomeTitle: String = "HELLO & WELCOME",
    welcomeSubtitle: String = "Sign in to chat with Kruzo AI, pick your favorite voice, and control your privacy settings.",
    availableVoices: List<String> = CloudAssistantConstants.CLOUD_VOICES,
    onContinueWithGoogle: (ageBracket: String) -> Unit,
    onSaveConsentForCurrentUser: (ageBracket: String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit
) {
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var voiceConsentAccepted by rememberSaveable { mutableStateOf(false) }
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var ageBracket by rememberSaveable { mutableStateOf("18+") }

    val canProceed = termsAccepted && voiceConsentAccepted && ageConfirmed && !isLoading

    val cardBg = if (isDarkTheme) Color(0xFF15172B) else Color(0xFFFFFFFF)
    val cardText = if (isDarkTheme) Color(0xFFF3F5FF) else Color(0xFF1A1E36)
    val cardMuted = if (isDarkTheme) Color(0xFFB3BBD9) else Color(0xFF5A6282)
    val pillBg = if (isDarkTheme) Color(0xFF232746) else Color(0xFFE7EEF6)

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
            // Centered card matching the starry-mountain reference composition
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .shadow(24.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
            ) {
                // Hero header banner featuring the user's glowing AI orb & soundwave artwork
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color.Black)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_login_orb),
                        contentDescription = "Kruzo AI glowing voice orb",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle gradient scrim so text remains razor sharp over the neon waves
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

                // Card Body
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = if (existingSignedInUser == null) "USER LOGIN" else "CONSENT & SETUP",
                        color = cardText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(14.dp))

                    // Pill status row mimicking reference icon input fields
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF6AE2FF) else Color(0xFF4259C9),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = existingSignedInUser?.email ?: "Google account sign-in",
                            color = cardText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Voice pill row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF6AE2FF) else Color(0xFF4259C9),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Voices: ${availableVoices.joinToString(", ")}",
                            color = cardMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Age confirmation selector (13+ / 18+)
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
                                modifier = Modifier.testTag("age_chip_$bracket")
                            )
                        }
                    }

                    // Required consent checkboxes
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
                                        .clickable(onClick = onOpenTermsOfService)
                                        .padding(vertical = 4.dp)
                                        .testTag("signup_terms_link")
                                )
                                Text(
                                    text = "Read Privacy",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    color = Color(0xFF3E63DD),
                                    modifier = Modifier
                                        .clickable(onClick = onOpenPrivacyPolicy)
                                        .padding(vertical = 4.dp)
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

                    // AI Disclosure notice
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

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFEBEE))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB71C1C)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Horizontal gradient pill CTA button matching the reference design
                    val ctaBrush = if (canProceed) {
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

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ctaBrush)
                            .clickable(enabled = canProceed) {
                                if (existingSignedInUser == null) {
                                    onContinueWithGoogle(ageBracket)
                                } else {
                                    onSaveConsentForCurrentUser(ageBracket)
                                }
                            }
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canProceed) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (existingSignedInUser == null) {
                                        "CONTINUE WITH GOOGLE"
                                    } else {
                                        "ACCEPT & CONTINUE"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    if (!canProceed && !isLoading) {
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
                        text = "Secured by Google Sign-In. Raw audio is never saved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer policy links over the dark mountain foreground
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier.testTag("login_footer_privacy")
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
                    modifier = Modifier.testTag("login_footer_terms")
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
 * and layered purple mountain silhouettes inspired by the reference artwork.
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

        // Sky gradient: deep indigo top -> violet-blue -> vivid sky cyan horizon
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

        // Shooting star streaks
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

        // Subtle star dots
        stars.forEachIndexed { idx, (fx, fy) ->
            val r = if (idx % 3 == 0) 3.5f else 2.2f
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = r,
                center = Offset(w * fx, h * fy)
            )
        }

        // Glowing cyan cloud puffs along the horizon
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

        // Far mountain ridge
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

        // Mid mountain ridge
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

        // Foreground dark purple ridge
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
