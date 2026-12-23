package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DAILY_FREE_EXPORTS
import com.example.data.DAILY_FREE_VOICE_MINUTES
import com.example.data.KruzoConfig
import com.example.data.OverlayStyle
import com.example.data.StudyBadge
import com.example.data.StudyLanguage
import com.example.data.StudyState
import com.example.data.VoiceGender
import com.example.data.localizedCopy
import com.example.firebase.RemoteAppConfig
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private val HairlineBorder = Color.White.copy(alpha = 0.08f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    cfg: KruzoConfig,
    study: StudyState,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    live: Boolean,
    offline: Boolean,
    audioLevel: Float,
    reply: String,
    noteCount: Int,
    activeGoalCount: Int,
    focusMinutes: Int,
    isKeyboardOpen: Boolean = false,
    remoteConfig: RemoteAppConfig = RemoteAppConfig.DEFAULT,
    isVerifiedAdmin: Boolean = false,
    onMic: () -> Unit,
    onStopSpeak: () -> Unit,
    onSend: (String) -> Unit,
    onToggleVoiceGender: () -> Unit,
    onHomeStyle: (OverlayStyle) -> Unit = {},
    onBottomBarStyle: (OverlayStyle) -> Unit = {},
    onOverlayStyle: (OverlayStyle) -> Unit = {},
    onApplyAllStyles: (OverlayStyle) -> Unit = {},
    onSaveOverlayName: (String) -> Unit = {},
    onToggleOverlay: (Boolean) -> Unit = {},
    onRevealSurprise: () -> Unit,
    onNav: (String) -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onOpenUpgrade: () -> Unit = {}
) {
    var input by remember { mutableStateOf("") }
    var planExpanded by remember { mutableStateOf(false) }
    var showCompanionSheet by remember { mutableStateOf(false) }
    val p = cfg.palette
    val copy = remember(study.language) { localizedCopy(study.language) }
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val nextDeadline = remember(study.deadlines, study.todayIso) {
        study.deadlines
            .mapNotNull { d -> d.daysRemaining(study.todayIso)?.let { days -> d to days } }
            .filter { it.second >= 0 }
            .minByOrNull { it.second }
    }

    fun hapticTap() {
        if (cfg.hapticFeedback && !study.lowDataMode) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (study.lowDataMode) Brush.verticalGradient(listOf(BgAmoled, BgAmoled))
                else Brush.verticalGradient(
                    listOf(
                        p.primary.copy(alpha = 0.13f),
                        BgAmoled,
                        BgAmoled
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            // 0. Remote Announcement & Admin Maintenance Bypass Banners
            if (isVerifiedAdmin && remoteConfig.maintenanceMode) {
                AdminBypassBanner(
                    label = "Maintenance mode is ON for regular users (admin bypass active).",
                    onOpenAdmin = { onNav("admin") }
                )
                Spacer(Modifier.height(10.dp))
            }
            if (remoteConfig.announcementEnabled && remoteConfig.announcementBanner.isNotBlank()) {
                RemoteAnnouncementBanner(message = remoteConfig.announcementBanner)
                Spacer(Modifier.height(12.dp))
            }

            // 1. Clean Top Header: Customizable Pet/Orb/Name Logo + Bold KRUZO AI + Streak Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_companion_logo")
                        .clip(CircleShape)
                        .border(1.5.dp, p.primary.copy(alpha = 0.7f), CircleShape)
                        .clickable {
                            hapticTap()
                            showCompanionSheet = true
                        }
                ) {
                    CompanionAvatar(
                        style = cfg.homeCompanionStyle,
                        cfg = cfg,
                        size = 44.dp,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        audioLevel = audioLevel,
                        showNameAsMonogram = true
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "KRUZO AI",
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (offline) "Offline ready • ${study.examTrack.label}"
                        else "${cfg.provider.shortName} • ${study.language.label}",
                        color = if (offline) StatusGreen else TextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_streak_pill")
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFF9800).copy(alpha = 0.14f))
                        .clickable { onNav("badges") }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Study streak",
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${study.streakDays}d",
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 1b. Persistent Language Toggle: English | Hinglish | Hindi
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                listOf(StudyLanguage.ENGLISH, StudyLanguage.HINGLISH, StudyLanguage.HINDI).forEach { lang ->
                    val selected = study.language == lang
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("lang_chip_${lang.name}")
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AccentCyan.copy(alpha = 0.18f) else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) AccentCyan else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                hapticTap()
                                onSetLanguage(lang)
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = lang.label,
                            color = if (selected) AccentCyan else TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 2. Spacious Hero: Localized Greeting + Quick Pet/Orb Voice Trigger
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${copy.greetingPrefix}, ${cfg.userName}",
                        color = TextPrimary,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            live -> "Live voice connected"
                            isListening -> copy.subtitleListening
                            isThinking -> copy.subtitleThinking
                            isSpeaking -> copy.subtitleSpeaking
                            else -> copy.subtitleIdle
                        },
                        color = if (isListening || isSpeaking || live) AccentCyan else TextMuted,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("home_pet_mic_button")
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    p.primary.copy(alpha = if (isListening || isSpeaking) 0.45f else 0.18f),
                                    p.secondary.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(
                            width = if (isListening || isSpeaking) 2.dp else 1.dp,
                            color = if (isListening || isSpeaking) p.primary else HairlineBorder,
                            shape = CircleShape
                        )
                        .clickable {
                            hapticTap()
                            onMic()
                        }
                ) {
                    Icon(
                        imageVector = when {
                            isSpeaking -> Icons.Rounded.Stop
                            isListening -> Icons.Rounded.GraphicEq
                            isThinking -> Icons.Rounded.AutoAwesome
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = stringResource(R.string.cd_talk),
                        tint = if (isListening || isSpeaking) Color.White else p.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Sleek Ask Pill Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(CardDark)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(26.dp))
                    .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            copy.askPlaceholder,
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = p.primary
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (input.isNotBlank()) {
                                hapticTap()
                                onSend(input)
                                input = ""
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_prompt_input"),
                    singleLine = true
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            hapticTap()
                            onSend(input)
                            input = ""
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    },
                    modifier = Modifier.testTag("home_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.cd_send), tint = p.primary)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Tiny breathable row: Male/Female voice switch + Quick offline prompt hints
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_voice_gender_toggle")
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardDark)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            hapticTap()
                            onToggleVoiceGender()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (cfg.voiceGender == VoiceGender.FEMALE) Icons.Rounded.Face3 else Icons.Rounded.Face,
                        contentDescription = "Switch voice gender",
                        tint = p.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${cfg.voiceGender.label} Voice",
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                MiniPromptChip("Pet / Orb / Name") {
                    hapticTap()
                    showCompanionSheet = true
                }
                copy.quickChips.forEach { (label, prompt) ->
                    MiniPromptChip(label) { hapticTap(); onSend(prompt) }
                }
            }

            AnimatedVisibility(visible = reply.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(p.cardTint)
                        .border(1.dp, p.primary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = if (isThinking) "$reply ▍" else reply,
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        if (isSpeaking) {
                            IconButton(onClick = onStopSpeak, modifier = Modifier.testTag("stop_speaking_button")) {
                                Icon(Icons.Rounded.Stop, stringResource(R.string.cd_stop_speaking), tint = p.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(reply))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.testTag("copy_reply_button")) {
                            Icon(Icons.Rounded.ContentCopy, stringResource(R.string.cd_copy), tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 2b. High-Value India Quick-Launch Grid (3 focused tools)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    copy.quickLaunchTitle,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (remoteConfig.billingEnabled) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_upgrade_pill")
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentCyan.copy(alpha = 0.14f))
                            .border(1.dp, AccentCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable {
                                hapticTap()
                                onOpenUpgrade()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(copy.upgradeLabel, color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_free_beta_badge")
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentEmerald.copy(alpha = 0.14f))
                            .border(1.dp, AccentEmerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable {
                                hapticTap()
                                onOpenUpgrade()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(copy.freeBetaBadge, color = AccentEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AiryTileCard(
                    title = "Exam & Viva",
                    subtitle = "Diploma • Viva",
                    icon = Icons.Rounded.School,
                    accent = AccentCyan,
                    testTag = "card_exam_viva",
                    modifier = Modifier.weight(1f)
                ) { onNav("exam_viva") }
                AiryTileCard(
                    title = "Protein Log",
                    subtitle = "${study.todayProteinGrams}/${study.proteinTargetGrams}g • ₹${study.todayProteinCostInr}",
                    icon = Icons.Rounded.FitnessCenter,
                    accent = AccentEmerald,
                    testTag = "card_protein_tracker",
                    modifier = Modifier.weight(1f)
                ) { onNav("protein_tracker") }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_reel_script")
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardDark)
                    .border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .clickable {
                        hapticTap()
                        onNav("reel_script")
                    }
                    .padding(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AccentCyan.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("9:16 Reel Script Engine", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Scroll-stopping hooks • Storybook, moral & creator scripts", color = TextMuted, fontSize = 12.sp, maxLines = 1)
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2c. Subtle Daily Free Usage Meters (drives clean upgrade conversion without blocking chat)
            val voiceSecs = study.effectiveVoiceSecondsToday
            val voiceDisplay = if (voiceSecs in 1..59) "${voiceSecs}s / ${DAILY_FREE_VOICE_MINUTES}m"
            else "${voiceSecs / 60} / ${DAILY_FREE_VOICE_MINUTES} min"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_usage_meters_card")
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .clickable { onOpenUpgrade() }
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(copy.usageTitle, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (remoteConfig.billingEnabled) "See Plans →" else "Free Beta • Tracking",
                        color = AccentEmerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) {
                        UsageMeterRow(
                            label = "Voice",
                            valueText = voiceDisplay,
                            progress = (voiceSecs / (DAILY_FREE_VOICE_MINUTES * 60f)).coerceIn(0f, 1f),
                            accent = AccentCyan
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        UsageMeterRow(
                            label = "Exports",
                            valueText = "${study.effectiveExportsToday} / $DAILY_FREE_EXPORTS",
                            progress = (study.effectiveExportsToday / DAILY_FREE_EXPORTS.toFloat()).coerceIn(0f, 1f),
                            accent = AccentEmerald
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 3. Airy "Aaj ka Plan" Card (compact by default, expandable to all 4 steps)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark)
                    .border(
                        1.dp,
                        if (study.isDailyPlanCompleteToday) StatusGreen.copy(alpha = 0.45f) else HairlineBorder,
                        RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { planExpanded = !planExpanded }
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (study.isDailyPlanCompleteToday) "Done for today ✅" else "Aaj ka Plan",
                            color = if (study.isDailyPlanCompleteToday) StatusGreen else TextPrimary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${study.completedStepsToday}/4 done • Next reward at ${study.nextStreakMilestone}d streak",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Icon(
                        imageVector = if (planExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (planExpanded) "Collapse plan" else "Expand plan",
                        tint = TextMuted
                    )
                }

                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { study.completedStepsToday / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (study.isDailyPlanCompleteToday) StatusGreen else p.primary,
                    trackColor = BgAmoled
                )

                AnimatedVisibility(visible = planExpanded) {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        PlanStepRow(
                            title = "25-Min Hinglish Lesson",
                            subtitle = study.examTrack.defaultSubject,
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            done = study.isLessonDoneToday,
                            accent = p.primary,
                            testTag = "plan_step_lesson"
                        ) { onNav("lesson") }

                        PlanStepRow(
                            title = "Exam Countdown",
                            subtitle = nextDeadline?.let { "${it.first.title} • ${it.second} din bache" } ?: "Add exam date",
                            icon = Icons.Rounded.CalendarMonth,
                            done = study.isDeadlinesCheckedToday,
                            accent = AccentCyan,
                            testTag = "plan_step_deadlines"
                        ) { onNav("deadlines") }

                        PlanStepRow(
                            title = "Pocket-Money Check",
                            subtitle = "₹${study.remainingBudgetInr} remaining",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            done = study.isPocketCheckedToday,
                            accent = AccentEmerald,
                            testTag = "plan_step_pocket"
                        ) { onNav("pocket") }

                        PlanStepRow(
                            title = "5-Question Hinglish Quiz",
                            subtitle = if (study.isQuizDoneToday) "Score: ${study.lastQuizScore}/5 • Done" else "Quick finish-line check",
                            icon = Icons.Rounded.Quiz,
                            done = study.isQuizDoneToday,
                            accent = AccentViolet,
                            testTag = "plan_step_quiz"
                        ) { onNav("daily_quiz") }
                    }
                }

                if (!study.isDailyPlanCompleteToday) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            hapticTap()
                            when {
                                !study.isLessonDoneToday -> onNav("lesson")
                                !study.isDeadlinesCheckedToday -> onNav("deadlines")
                                !study.isPocketCheckedToday -> onNav("pocket")
                                else -> onNav("daily_quiz")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_aaj_ka_plan_button")
                    ) {
                        Text("Start Aaj ka Plan", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 4. Sealed Daily Surprise: "Aapka Asar"
            AnimatedContent(
                targetState = study.isSurpriseRevealedToday,
                label = "aapka_asar_reveal"
            ) { revealed ->
                if (!revealed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aapka_asar_sealed_card")
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF21173A), CardDark))
                            )
                            .border(1.dp, AccentViolet.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                            .clickable {
                                hapticTap()
                                onRevealSurprise()
                            }
                            .padding(20.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AccentViolet.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                Icons.Rounded.CardGiftcard,
                                contentDescription = stringResource(R.string.cd_reveal_surprise),
                                tint = AccentPink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Aapka Asar", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Tap once today to reveal your real impact ✨",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    val surpriseBadge = study.pendingSurpriseBadgeId?.let { id ->
                        StudyBadge.entries.firstOrNull { it.id == id }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aapka_asar_revealed_card")
                            .clip(RoundedCornerShape(24.dp))
                            .background(CardDark)
                            .border(1.dp, AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Text(
                            "Aapka Asar • Real Data Only",
                            color = AccentEmerald,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ImpactStatChip("Helped", "${study.totalStudentsHelped}", Modifier.weight(1f))
                            ImpactStatChip("Notes", "$noteCount", Modifier.weight(1f))
                            if (!study.hideRank) {
                                ImpactStatChip("Progress", "+${study.progressDelta}", Modifier.weight(1f))
                            } else {
                                ImpactStatChip("Rank", "Hidden", Modifier.weight(1f))
                            }
                        }
                        if (surpriseBadge != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Surprise Badge: ${surpriseBadge.title}!",
                                color = Color(0xFFFFB300),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            // 5. Spacious 2x2 Main Shortcuts Grid
            Text(
                "Explore",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (remoteConfig.neuralLensEnabled) {
                    AiryTileCard(
                        title = "Photo Doubt",
                        subtitle = "Scan & solve",
                        icon = Icons.Rounded.PhotoCamera,
                        accent = AccentPink,
                        testTag = "card_neural_lens",
                        modifier = Modifier.weight(1f)
                    ) { onNav("lens") }
                }
                AiryTileCard(
                    title = "Chat Memory",
                    subtitle = "Saved doubts",
                    icon = Icons.Rounded.Forum,
                    accent = AccentEmerald,
                    testTag = "card_chat_memory",
                    modifier = Modifier.weight(1f)
                ) { onNav("chat") }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AiryTileCard(
                    title = "Goals & Habits",
                    subtitle = if (activeGoalCount > 0) "$activeGoalCount active" else "Build streaks",
                    icon = Icons.Rounded.Flag,
                    accent = Color(0xFFFF9800),
                    testTag = "card_goals",
                    modifier = Modifier.weight(1f)
                ) { onNav("goals") }
                AiryTileCard(
                    title = "Badges & Share",
                    subtitle = "WhatsApp card",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = Color(0xFFFFB300),
                    testTag = "card_badges",
                    modifier = Modifier.weight(1f)
                ) { onNav("badges") }
            }

            Spacer(Modifier.height(22.dp))

            // 6. Clean horizontal strip for secondary power tools (keeps Home super airy!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                if (remoteConfig.creativeStudioEnabled) {
                    StudioShortcutChip("Image & Video", Icons.Rounded.AutoAwesome, AccentViolet, "chip_creative_studio") { onNav("creative") }
                }
                StudioShortcutChip("Focus (${focusMinutes}m)", Icons.Rounded.Timer, AccentCyan, "chip_focus") { onNav("focus") }
                StudioShortcutChip("Weekly Test", Icons.Rounded.Quiz, AccentViolet, "chip_weekly_test") { onNav("weekly_test") }
                StudioShortcutChip("Voice Studio", Icons.AutoMirrored.Rounded.VolumeUp, AccentEmerald, "chip_voice_studio") { onNav("voice") }
                StudioShortcutChip("Fonts & Overlay", Icons.Rounded.Tune, p.secondary, "chip_aura") { onNav("aura") }
                StudioShortcutChip("Prompts", Icons.Rounded.Style, p.primary, "chip_prompts") { onNav("prompts") }
                StudioShortcutChip("Trust & Privacy", Icons.Rounded.PrivacyTip, StatusGreen, "chip_dpdp_privacy") { onNav("privacy") }
            }

            if (remoteConfig.byokModeEnabled) {
                Spacer(Modifier.height(22.dp))

                // 7. Subtle API Key Status Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_api_banner")
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardDark)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                        .clickable { onNav("api") }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                Icon(
                    imageVector = if (cfg.hasAnyActiveKey) Icons.Rounded.AutoAwesome else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = if (cfg.hasAnyActiveKey) StatusGreen else p.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (cfg.hasAnyActiveKey) "${cfg.provider.shortName} Connected" else "Add API Key (Optional)",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (cfg.hasAnyActiveKey) "Encrypted on device" else "Offline Q&A already works • Tap for cloud AI",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }
            }
            }

            Spacer(
                Modifier
                    .height(if (isKeyboardOpen) 20.dp else 112.dp)
                    .then(if (!isKeyboardOpen) Modifier.navigationBarsPadding() else Modifier)
            )
        }
    }

    if (showCompanionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCompanionSheet = false },
            sheetState = sheetState,
            containerColor = BgAmoled
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    "Pet, Orb & Overlay Name",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pick where you want Pet, Orb, or your own Name.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                CompanionStudioSection(
                    cfg = cfg,
                    onHomeStyle = onHomeStyle,
                    onBottomBarStyle = onBottomBarStyle,
                    onOverlayStyle = onOverlayStyle,
                    onApplyAll = onApplyAllStyles,
                    onSaveOverlayName = onSaveOverlayName,
                    onToggleOverlay = onToggleOverlay
                )
            }
        }
    }
}

@Composable
private fun MiniPromptChip(label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun AiryTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(22.dp))
            .background(CardDark)
            .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f))
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}

@Composable
private fun PlanStepRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    done: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .background(BgAmoled.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (done) "Completed" else "Pending",
            tint = if (done) StatusGreen else accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Icon(icon, contentDescription = null, tint = if (done) TextMuted else accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (done) TextMuted else TextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        }
    }
}

@Composable
private fun ImpactStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BgAmoled.copy(alpha = 0.65f))
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Text(value, color = TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, color = TextMuted, fontSize = 11.5.sp, maxLines = 1)
    }
}

@Composable
private fun StudioShortcutChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = TextPrimary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
