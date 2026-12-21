package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiProvider
import com.example.data.ConnectionTestState
import com.example.data.KruzoConfig
import com.example.data.KruzoPalette
import com.example.data.KruzoPersona
import com.example.data.OfflineNote
import com.example.data.OrbType
import com.example.data.OverlayStyle
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun BiometricLockGate(
    title: String,
    subtitle: String,
    accent: Color,
    onUnlockClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled)
            .padding(28.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(CardDark)
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                .padding(26.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    Icons.Rounded.Fingerprint,
                    contentDescription = stringResource(R.string.cd_unlock_vault),
                    tint = accent,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onUnlockClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("biometric_unlock_button")
            ) {
                Text("Unlock Vault", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    cfg: KruzoConfig,
    noteCount: Int,
    remoteConfig: com.example.firebase.RemoteAppConfig = com.example.firebase.RemoteAppConfig.DEFAULT,
    isVerifiedAdmin: Boolean = false,
    onNav: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onSaveName: (String) -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var nameInput by remember(cfg.userName) { mutableStateOf(cfg.userName) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                "Settings",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                "Personalize KRUZO AI & manage encrypted keys",
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(14.dp))

            // Profile name card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = p.primary)
                Spacer(Modifier.width(10.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onSaveName(nameInput)
                            focusManager.clearFocus()
                            keyboard?.hide()
                            Toast.makeText(context, "Display name saved", Toast.LENGTH_SHORT).show()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = p.primary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedLabelColor = p.primary,
                        unfocusedLabelColor = TextMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_name_input")
                )
                IconButton(
                    onClick = {
                        onSaveName(nameInput)
                        focusManager.clearFocus()
                        keyboard?.hide()
                        Toast.makeText(context, "Display name saved", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("settings_save_name_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.cd_save), tint = p.primary)
                }
            }

            Spacer(Modifier.height(12.dp))

            SettingRow(
                title = "Account, Privacy & Legal",
                subtitle = "Google account, cloud voices, history, export & delete",
                icon = Icons.Rounded.Person,
                accent = AccentCyan,
                testTag = "settings_account_row",
                badge = "CLOUD"
            ) { onNav("account") }

            if (isVerifiedAdmin) {
                SettingRow(
                    title = "Admin Remote Control",
                    subtitle = "Live banners, voices, feature switches, maintenance & reports",
                    icon = Icons.Rounded.AdminPanelSettings,
                    accent = Color(0xFFFFB300),
                    testTag = "settings_admin_row",
                    badge = "ADMIN"
                ) { onNav("admin") }
            }

            if (remoteConfig.byokModeEnabled) {
                SettingRow(
                    title = "API & Voice Setup",
                    subtitle = "${cfg.provider.shortName} • ${if (cfg.hasAnyActiveKey) "Key encrypted & active" else "Tap to paste key"}",
                    icon = Icons.Rounded.CloudQueue,
                    accent = p.primary,
                    testTag = "settings_api_row",
                    badge = if (cfg.hasAnyActiveKey) "ACTIVE" else "SETUP"
                ) { onNav("api") }
            }

            if (remoteConfig.creativeStudioEnabled) {
                SettingRow(
                    title = "AI Image & Video Studio",
                    subtitle = "Generate images & Veo videos with your own API key",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = AccentViolet,
                    testTag = "settings_creative_row",
                    badge = "NEW"
                ) { onNav("creative") }
            }

            SettingRow(
                title = "Personas & System Prompts",
                subtitle = "Active: ${cfg.persona.title}",
                icon = Icons.Rounded.AutoAwesome,
                accent = p.secondary,
                testTag = "settings_personas_row",
                badge = cfg.persona.shortLabel.uppercase()
            ) { onNav("personas") }

            SettingRow(
                title = "Offline Notes",
                subtitle = "Voice notes stored on this device",
                icon = Icons.AutoMirrored.Rounded.Notes,
                accent = AccentEmerald,
                testTag = "settings_notes_row",
                badge = "$noteCount"
            ) { onNav("notes") }

            SettingRow(
                title = "Orb Customization",
                subtitle = "${cfg.orbType.displayName} • Size ${(cfg.orbSize * 100).toInt()}%",
                icon = Icons.Rounded.Palette,
                accent = AccentCyan,
                testTag = "settings_orb_row"
            ) { onNav("orb") }

            SettingRow(
                title = "Pet, Orb, Fonts & Overlay",
                subtitle = "Home: ${cfg.homeCompanionStyle.shortLabel} • Overlay: ${cfg.overlayStyle.shortLabel} (${cfg.displayOverlayName})",
                icon = Icons.Rounded.Tune,
                accent = AccentViolet,
                testTag = "settings_aura_row"
            ) { onNav("aura") }

            SettingRow(
                title = "Goal Crusher & Habits",
                subtitle = "AI 5-step plans, Next Best Action & streaks",
                icon = Icons.Rounded.Flag,
                accent = Color(0xFFFF9800),
                testTag = "settings_goals_row",
                badge = "NEW"
            ) { onNav("goals") }

            SettingRow(
                title = "Prompt Library",
                subtitle = "Saved workflows, 80/20 plans & shortcuts",
                icon = Icons.Rounded.Style,
                accent = p.secondary,
                testTag = "settings_prompts_row"
            ) { onNav("prompts") }

            SettingRow(
                title = "Focus Studio",
                subtitle = "Pomodoro timer, task lock & Daily Brief",
                icon = Icons.Rounded.Timer,
                accent = AccentCyan,
                testTag = "settings_focus_row"
            ) { onNav("focus") }

            SettingRow(
                title = "Voice Studio",
                subtitle = "${cfg.voiceGender.label} voice • Speed & auto-speak",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                accent = AccentEmerald,
                testTag = "settings_voice_row"
            ) { onNav("voice") }

            SettingRow(
                title = "Badges & WhatsApp Share",
                subtitle = "6 progress badges, streaks & free mock test invite",
                icon = Icons.Rounded.EmojiEvents,
                accent = Color(0xFFFFB300),
                testTag = "settings_badges_row"
            ) { onNav("badges") }

            SettingRow(
                title = "Weekly Mock Test",
                subtitle = "10-question Hinglish practice test",
                icon = Icons.Rounded.Quiz,
                accent = AccentCyan,
                testTag = "settings_weekly_test_row"
            ) { onNav("weekly_test") }

            SettingRow(
                title = "Trust & Privacy Controls",
                subtitle = "Local storage, Low-Data mode, quiet hours & reset",
                icon = Icons.Rounded.PrivacyTip,
                accent = StatusGreen,
                testTag = "settings_privacy_row"
            ) { onNav("privacy") }

            Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Streaming Token Replies",
                subtitle = "Type cloud AI responses live word by word",
                checked = cfg.streamingEnabled,
                accent = p.primary,
                testTag = "toggle_streaming"
            ) { onToggle("streaming", it) }
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Biometric Vault Lock",
                subtitle = "Require fingerprint/PIN for API keys & Chat Memory",
                checked = cfg.biometricLockEnabled,
                accent = p.primary,
                testTag = "toggle_biometric_lock"
            ) { onToggle("biometric", it) }
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Force Offline Mode",
                subtitle = "Keep all commands strictly on-device",
                checked = cfg.forceOfflineMode,
                accent = p.primary,
                testTag = "toggle_offline_mode"
            ) { onToggle("offline", it) }
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Floating Companion Overlay",
                subtitle = "Active style: ${cfg.overlayStyle.label} (switch anytime)",
                checked = cfg.overlayEnabled,
                accent = p.primary,
                testTag = "toggle_floating_orb"
            ) { onToggle("overlay", it) }
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Aura Border Mode",
                subtitle = "Animated glowing edge frame on screen",
                checked = cfg.auraBorderMode,
                accent = p.primary,
                testTag = "toggle_aura_border"
            ) { onToggle("border", it) }
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Haptic Feedback",
                subtitle = "Subtle tactile ticks on orb & theme taps",
                checked = cfg.hapticFeedback,
                accent = p.primary,
                testTag = "toggle_haptics"
            ) { onToggle("haptic", it) }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
fun PersonaScreen(
    cfg: KruzoConfig,
    onSave: (KruzoPersona, String?) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    var selected by remember { mutableStateOf(cfg.persona) }
    var customPrompt by remember(cfg.customSystemPrompt) {
        mutableStateOf(cfg.customSystemPrompt.ifBlank { KruzoPersona.CUSTOM.defaultPrompt })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("persona_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text("AI Personas", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Choose how Kruzo thinks and responds. Use {name} inside custom prompts to insert your display name.",
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))

            KruzoPersona.entries.forEach { item ->
                val active = selected == item
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("persona_option_${item.name.lowercase()}")
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) p.cardTint else CardDark)
                        .border(1.dp, if (active) p.primary else CardBorder, RoundedCornerShape(18.dp))
                        .clickable { selected = item }
                        .padding(12.dp)
                ) {
                    RadioButton(
                        selected = active,
                        onClick = { selected = item },
                        colors = RadioButtonDefaults.colors(selectedColor = p.primary)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(item.description, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (selected == KruzoPersona.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    label = { Text("Custom System Prompt") },
                    minLines = 4,
                    maxLines = 7,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.primary,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("persona_custom_prompt_input")
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(selected, if (selected == KruzoPersona.CUSTOM) customPrompt else null)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("persona_save_button")
            ) {
                Text("Activate ${selected.shortLabel} Persona", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ApiSetupScreen(
    cfg: KruzoConfig,
    testState: ConnectionTestState,
    vaultLocked: Boolean,
    onRequestUnlock: () -> Unit,
    onLockVault: () -> Unit,
    onSave: (AiProvider, String, String, String, Boolean, String, String) -> Unit,
    onClearKey: (AiProvider) -> Unit,
    onTest: (AiProvider, String, String, String) -> Unit,
    onResetTest: () -> Unit,
    onBack: () -> Unit
) {
    DisposableEffect(Unit) {
        onDispose { onResetTest() }
    }

    if (vaultLocked) {
        BiometricLockGate(
            title = "API Vault Locked",
            subtitle = "Verify your identity to view or edit your encrypted API keys.",
            accent = cfg.palette.primary,
            onUnlockClick = onRequestUnlock
        )
        return
    }

    val p = cfg.palette
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var selectedProvider by remember { mutableStateOf(cfg.provider) }
    var draftKeys by remember(cfg.apiKeys) { mutableStateOf(cfg.apiKeys) }
    var draftModels by remember(cfg.modelNames) { mutableStateOf(cfg.modelNames) }
    var customUrl by remember(cfg.customEndpoint) { mutableStateOf(cfg.customEndpoint) }
    var useLive by remember(cfg.useGeminiLiveVoice) { mutableStateOf(cfg.useGeminiLiveVoice) }
    var liveModel by remember(cfg.geminiLiveModel) { mutableStateOf(cfg.geminiLiveModel) }
    var voice by remember(cfg.geminiVoiceName) { mutableStateOf(cfg.geminiVoiceName) }
    var showKey by remember { mutableStateOf(false) }

    val currentKey = draftKeys[selectedProvider].orEmpty()
    val currentModel = draftModels[selectedProvider].orEmpty().ifBlank { selectedProvider.defaultModel }
    val customUrlInvalid = selectedProvider == AiProvider.CUSTOM &&
        customUrl.isNotBlank() &&
        !customUrl.trim().startsWith("https://")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("api_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    "API & Voice Setup",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (cfg.biometricLockEnabled) {
                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("api_lock_vault_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Lock vault", tint = p.primary)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Security callout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StatusGreen.copy(alpha = 0.10f))
                    .border(1.dp, StatusGreen.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = StatusGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Encrypted with Android Keystore and stored locally on this device only. Cloud backup is disabled.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Select Provider", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))

            AiProvider.entries.forEach { item ->
                val isSelected = selectedProvider == item
                val hasSavedKey = draftKeys[item].orEmpty().isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .testTag("provider_option_${item.name.lowercase()}")
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) p.cardTint else CardDark)
                        .border(
                            1.dp,
                            if (isSelected) p.primary.copy(alpha = 0.7f) else CardBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            selectedProvider = item
                            onResetTest()
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            selectedProvider = item
                            onResetTest()
                        },
                        colors = RadioButtonDefaults.colors(selectedColor = p.primary)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            item.defaultModel,
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (hasSavedKey) {
                        Text(
                            "SAVED",
                            color = StatusGreen,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(StatusGreen.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "${selectedProvider.shortName} API Key",
                color = TextPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = currentKey,
                onValueChange = { newVal ->
                    draftKeys = draftKeys.toMutableMap().apply { put(selectedProvider, newVal) }
                    onResetTest()
                },
                placeholder = { Text("Paste key (${selectedProvider.keyHint})", color = TextMuted) },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = 13.sp,
                    color = TextPrimary
                ),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentKey.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    draftKeys = draftKeys.toMutableMap().apply { put(selectedProvider, "") }
                                    onClearKey(selectedProvider)
                                    Toast.makeText(context, "${selectedProvider.shortName} key cleared", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("api_clear_key_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_key),
                                    tint = TextMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("api_toggle_visibility_button")
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                                tint = TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.primary,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    cursorColor = p.primary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_key_input")
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotEmpty()) {
                            draftKeys = draftKeys.toMutableMap().apply { put(selectedProvider, pasted) }
                            onResetTest()
                            Toast.makeText(context, "Key pasted", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("api_paste_button")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste Key", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onTest(selectedProvider, currentKey, currentModel, customUrl) },
                    enabled = testState !is ConnectionTestState.Testing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("api_test_button")
                ) {
                    if (testState is ConnectionTestState.Testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = p.primary
                        )
                    } else {
                        Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Test Key", maxLines = 1)
                }
            }

            AnimatedVisibility(visible = testState is ConnectionTestState.Success || testState is ConnectionTestState.Error) {
                val isOk = testState is ConnectionTestState.Success
                val statusColor = if (isOk) StatusGreen else StatusRed
                val message = when (testState) {
                    is ConnectionTestState.Success -> "Connected (${testState.latencyMs} ms) • ${testState.detail}"
                    is ConnectionTestState.Error -> testState.message
                    else -> ""
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("api_test_result")
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(message, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = currentModel,
                onValueChange = { m ->
                    draftModels = draftModels.toMutableMap().apply { put(selectedProvider, m) }
                },
                label = { Text("Model ID") },
                textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = TextPrimary),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.primary,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    focusedLabelColor = p.primary,
                    unfocusedLabelColor = TextMuted
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_model_input")
            )

            if (selectedProvider.presetModels.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    selectedProvider.presetModels.forEach { preset ->
                        FilterChip(
                            selected = currentModel == preset,
                            onClick = {
                                draftModels = draftModels.toMutableMap().apply { put(selectedProvider, preset) }
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (selectedProvider == AiProvider.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = { Text("Custom HTTPS Endpoint URL") },
                    placeholder = { Text("https://your-server.com/v1/chat/completions") },
                    isError = customUrlInvalid,
                    supportingText = if (customUrlInvalid) {
                        { Text("Endpoint URL must start with https://", color = StatusRed) }
                    } else null,
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = TextPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.primary,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_custom_url_input")
                )
            }

            if (selectedProvider == AiProvider.GEMINI) {
                Spacer(Modifier.height(16.dp))
                ToggleRow(
                    title = "Gemini Live Voice",
                    subtitle = "Low-latency real-time spoken WebSocket chat",
                    checked = useLive,
                    accent = p.primary,
                    testTag = "toggle_gemini_live"
                ) { useLive = it }

                if (useLive) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = liveModel,
                        onValueChange = { liveModel = it },
                        label = { Text("Gemini Live Model ID") },
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = TextPrimary),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = CardDark,
                            unfocusedContainerColor = CardDark
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_live_model_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Live Voice Persona", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp)
                    ) {
                        listOf("Fola", "Bodi", "Aoede", "Kore", "Puck", "Charon", "Fenrir").forEach { v ->
                            FilterChip(
                                selected = voice == v,
                                onClick = { voice = v },
                                label = { Text(v) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    onSave(selectedProvider, currentKey, currentModel, customUrl, useLive, liveModel, voice)
                    onBack()
                },
                enabled = !customUrlInvalid,
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("api_save_button")
            ) {
                Text(
                    "Save & Activate ${selectedProvider.shortName}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun OrbCustomScreen(
    cfg: KruzoConfig,
    onSave: (OrbType, Float, Float, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var type by remember { mutableStateOf(cfg.orbType) }
    var size by remember { mutableFloatStateOf(cfg.orbSize) }
    var hue by remember { mutableFloatStateOf(cfg.orbHue) }
    var border by remember { mutableStateOf(cfg.auraBorderMode) }
    val p = cfg.palette

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("orb_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text("Orb Studio", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            }

            Spacer(Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            ) {
                KruzoOrb(type, hue, size, false, false, baseSize = 185.dp, showMic = false)
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OrbType.entries.forEach { t ->
                    val selected = type == t
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) p.primary else CardDark)
                            .border(1.dp, if (selected) p.primary else CardBorder, RoundedCornerShape(14.dp))
                            .clickable { type = t }
                    ) {
                        Text(t.displayName, color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("Orb Size • ${(size * 100).toInt()}%", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = size,
                onValueChange = { size = it },
                valueRange = 0.6f..1.15f,
                colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
            )

            Spacer(Modifier.height(10.dp))
            Text("Orb Glow Hue • ${hue.toInt()}°", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = hue,
                onValueChange = { hue = it },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.hsv(hue, 0.9f, 1f),
                    activeTrackColor = Color.hsv(hue, 0.9f, 1f)
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                        )
                    )
            )

            Spacer(Modifier.height(18.dp))
            ToggleRow(
                title = "Aura Border Mode",
                subtitle = "Project a subtle animated glow around the screen",
                checked = border,
                accent = p.primary,
                testTag = "orb_border_toggle"
            ) { border = it }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onSave(type, size, hue, border)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("orb_apply_button")
            ) {
                Text("Apply Orb Style", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AuraControlScreen(
    cfg: KruzoConfig,
    onPalette: (KruzoPalette) -> Unit,
    onFontStyle: (AppFontStyle) -> Unit,
    onHomeStyle: (OverlayStyle) -> Unit = {},
    onBottomBarStyle: (OverlayStyle) -> Unit = {},
    onOverlayStyle: (OverlayStyle) -> Unit,
    onApplyAllStyles: (OverlayStyle) -> Unit = {},
    onSaveOverlayName: (String) -> Unit = {},
    onToggle: (String, Boolean) -> Unit,
    onNav: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("aura_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text("Pet, Orb, Fonts & Overlay", color = TextPrimary, style = MaterialTheme.typography.headlineMedium)
            }

            Spacer(Modifier.height(14.dp))
            Text("Companion & Overlay Picker", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))
            CompanionStudioSection(
                cfg = cfg,
                onHomeStyle = onHomeStyle,
                onBottomBarStyle = onBottomBarStyle,
                onOverlayStyle = onOverlayStyle,
                onApplyAll = onApplyAllStyles,
                onSaveOverlayName = onSaveOverlayName,
                onToggleOverlay = { onToggle("overlay", it) }
            )

            Spacer(Modifier.height(22.dp))
            Text("Premium Font Style", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))
            AppFontStyle.entries.forEach { fs ->
                val active = cfg.fontStyle == fs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("font_style_${fs.name.lowercase()}")
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) p.cardTint else CardDark)
                        .border(1.dp, if (active) p.primary else CardBorder, RoundedCornerShape(18.dp))
                        .clickable { onFontStyle(fs) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(fs.label, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(fs.tagline, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = p.primary)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("Color Themes", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))

            KruzoPalette.entries.forEach { pal ->
                val selected = cfg.palette == pal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("aura_theme_${pal.name.lowercase()}")
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) pal.cardTint else CardDark)
                        .border(1.dp, if (selected) pal.primary else CardBorder, RoundedCornerShape(18.dp))
                        .clickable { onPalette(pal) }
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(pal.primary, pal.secondary)))
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        pal.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = pal.primary)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            ToggleRow(
                title = "Aura Border Mode",
                subtitle = "Animated edge lighting around the app",
                checked = cfg.auraBorderMode,
                accent = p.primary,
                testTag = "aura_border_toggle"
            ) { onToggle("border", it) }
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                title = "Force Offline Mode",
                subtitle = "Run built-in Q&A and device commands offline",
                checked = cfg.forceOfflineMode,
                accent = p.primary,
                testTag = "aura_offline_toggle"
            ) { onToggle("offline", it) }
            Spacer(Modifier.height(14.dp))
            SettingRow(
                title = "Open Offline Notes",
                subtitle = "View & manage voice-saved notes",
                icon = Icons.AutoMirrored.Rounded.Notes,
                accent = AccentEmerald,
                testTag = "aura_notes_row"
            ) { onNav("notes") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun NotesScreen(
    notes: List<OfflineNote>,
    cfg: KruzoConfig,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClear: () -> Unit,
    onNoteShared: () -> Unit = {},
    onBack: () -> Unit
) {
    val p = cfg.palette
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notes_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text(
                    "Offline Notes",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (notes.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.testTag("notes_clear_button")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear notes", tint = TextMuted)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Add an offline note...", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (draft.isNotBlank()) {
                                onAdd(draft)
                                draft = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notes_input")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAdd(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.testTag("notes_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add note", tint = p.primary)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (notes.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No notes yet", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Say \"Save note ...\" or add one above.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                                .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(note.text, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                                if (note.time.isNotBlank()) {
                                    Text(note.time, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, "Aaj ka Plan Note:\n${note.text}")
                                }
                                runCatching {
                                    onNoteShared()
                                    context.startActivity(android.content.Intent.createChooser(intent, "Share note"))
                                }
                            }) {
                                Icon(Icons.Rounded.Share, stringResource(R.string.cd_share_note), tint = p.secondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { clipboard.setText(AnnotatedString(note.text)) }) {
                                Icon(Icons.Rounded.ContentCopy, stringResource(R.string.cd_copy), tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDelete(note.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
