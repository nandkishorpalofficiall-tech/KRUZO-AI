package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.firebase.CloudAssistantConstants
import com.example.firebase.ProblemReport
import com.example.firebase.RemoteAppConfig
import com.example.firebase.RemoteConfigConstants
import com.example.firebase.RemoteConfigRepository
import com.example.firebase.RemoteConfigStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

/**
 * Verified-admin-only Remote Control screen backed by /app_config/public in Firestore.
 * Firestore security rules independently enforce email_verified == true && email == ADMIN_EMAIL.
 */
@Composable
fun AdminConsoleScreen(
    currentConfig: RemoteAppConfig,
    status: RemoteConfigStatus,
    remoteRepo: RemoteConfigRepository,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val currentUser = Firebase.auth.currentUser
    val isAdmin = RemoteConfigConstants.isVerifiedAdmin(currentUser)

    if (!isAdmin) {
        Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Access denied",
                    tint = Color(0xFFC62828),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Admin Access Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "This console is restricted to the verified admin Google account. Firestore rules also block all non-admin writes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onBack, modifier = Modifier.testTag("admin_denied_back_button")) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    var welcomeTitle by remember(currentConfig) { mutableStateOf(currentConfig.welcomeTitle) }
    var welcomeSubtitle by remember(currentConfig) { mutableStateOf(currentConfig.welcomeSubtitle) }
    var announcementEnabled by remember(currentConfig) { mutableStateOf(currentConfig.announcementEnabled) }
    var announcementBanner by remember(currentConfig) { mutableStateOf(currentConfig.announcementBanner) }
    var termsUrl by remember(currentConfig) { mutableStateOf(currentConfig.termsUrl) }
    var privacyUrl by remember(currentConfig) { mutableStateOf(currentConfig.privacyUrl) }
    var availableVoices by remember(currentConfig) { mutableStateOf(currentConfig.availableVoices.toSet()) }
    var defaultVoice by remember(currentConfig) { mutableStateOf(currentConfig.defaultVoice) }
    var assistantInstructions by remember(currentConfig) { mutableStateOf(currentConfig.assistantInstructions) }
    var cloudAiEnabled by remember(currentConfig) { mutableStateOf(currentConfig.cloudAiEnabled) }
    var voiceEnabled by remember(currentConfig) { mutableStateOf(currentConfig.voiceEnabled) }
    var creativeStudioEnabled by remember(currentConfig) { mutableStateOf(currentConfig.creativeStudioEnabled) }
    var neuralLensEnabled by remember(currentConfig) { mutableStateOf(currentConfig.neuralLensEnabled) }
    var byokModeEnabled by remember(currentConfig) { mutableStateOf(currentConfig.byokModeEnabled) }
    var billingEnabled by remember(currentConfig) { mutableStateOf(currentConfig.billingEnabled) }
    var maintenanceMode by remember(currentConfig) { mutableStateOf(currentConfig.maintenanceMode) }
    var maintenanceMessage by remember(currentConfig) { mutableStateOf(currentConfig.maintenanceMessage) }
    var minVersionInput by remember(currentConfig) { mutableStateOf(currentConfig.minAppVersionCode.toString()) }
    var dailyLimitInput by remember(currentConfig) { mutableStateOf(currentConfig.dailyAiLimit.toString()) }
    var maxPromptInput by remember(currentConfig) { mutableStateOf(currentConfig.maxPromptLength.toString()) }

    var isSaving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var reports by remember { mutableStateOf<List<ProblemReport>>(emptyList()) }

    LaunchedEffect(isAdmin) {
        remoteRepo.observeAllProblemReportsForAdmin().collect { reports = it }
    }

    fun applyConfigToDraft(cfg: RemoteAppConfig) {
        welcomeTitle = cfg.welcomeTitle
        welcomeSubtitle = cfg.welcomeSubtitle
        announcementEnabled = cfg.announcementEnabled
        announcementBanner = cfg.announcementBanner
        termsUrl = cfg.termsUrl
        privacyUrl = cfg.privacyUrl
        availableVoices = cfg.availableVoices.toSet()
        defaultVoice = cfg.defaultVoice
        assistantInstructions = cfg.assistantInstructions
        cloudAiEnabled = cfg.cloudAiEnabled
        voiceEnabled = cfg.voiceEnabled
        creativeStudioEnabled = cfg.creativeStudioEnabled
        neuralLensEnabled = cfg.neuralLensEnabled
        byokModeEnabled = cfg.byokModeEnabled
        billingEnabled = cfg.billingEnabled
        maintenanceMode = cfg.maintenanceMode
        maintenanceMessage = cfg.maintenanceMessage
        minVersionInput = cfg.minAppVersionCode.toString()
        dailyLimitInput = cfg.dailyAiLimit.toString()
        maxPromptInput = cfg.maxPromptLength.toString()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Admin Remote Control",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = scheme.outline.copy(alpha = 0.35f))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Sync status chip
                    val (statusIcon, statusText, statusTint) = when (status) {
                        is RemoteConfigStatus.Live -> Triple(
                            Icons.Rounded.CloudDone,
                            "Live Firestore Sync • Changes reach all users instantly",
                            Color(0xFF2E7D32)
                        )
                        is RemoteConfigStatus.CachedOffline -> Triple(
                            Icons.Rounded.CloudOff,
                            "Cached Offline Config • Will sync when online",
                            Color(0xFFEF6C00)
                        )
                        is RemoteConfigStatus.Defaults -> Triple(
                            Icons.Rounded.CloudOff,
                            "Using Safe Defaults • Save once to create /app_config/public",
                            scheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(statusTint.copy(alpha = 0.12f))
                            .border(1.dp, statusTint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(statusText, style = MaterialTheme.typography.labelMedium, color = statusTint)
                            Text(
                                "Verified Admin: ${currentUser?.email.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // 1. Welcome Text & Banner
                    AdminSectionCard(title = "Welcome Text & Announcement") {
                        OutlinedTextField(
                            value = welcomeTitle,
                            onValueChange = { welcomeTitle = it.take(RemoteConfigConstants.MAX_WELCOME_TITLE_LEN) },
                            label = { Text("Welcome Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_welcome_title")
                        )
                        OutlinedTextField(
                            value = welcomeSubtitle,
                            onValueChange = { welcomeSubtitle = it.take(RemoteConfigConstants.MAX_WELCOME_SUBTITLE_LEN) },
                            label = { Text("Welcome Subtitle") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_welcome_subtitle")
                        )
                        AdminSwitchRow("Show announcement banner", announcementEnabled) {
                            announcementEnabled = it
                        }
                        OutlinedTextField(
                            value = announcementBanner,
                            onValueChange = { announcementBanner = it.take(RemoteConfigConstants.MAX_BANNER_LEN) },
                            label = { Text("Announcement banner text") },
                            placeholder = { Text("New voices available! Check Voice Studio.") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_banner_input")
                        )
                    }

                    // 2. Legal Links (HTTPS enforced)
                    AdminSectionCard(title = "Privacy & Terms Links (HTTPS only)") {
                        OutlinedTextField(
                            value = privacyUrl,
                            onValueChange = { privacyUrl = it.take(RemoteConfigConstants.MAX_URL_LEN) },
                            label = { Text("Privacy Policy URL (https://...)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            isError = !RemoteConfigConstants.isSafeHttpsUrl(privacyUrl),
                            modifier = Modifier.fillMaxWidth().testTag("admin_privacy_url")
                        )
                        OutlinedTextField(
                            value = termsUrl,
                            onValueChange = { termsUrl = it.take(RemoteConfigConstants.MAX_URL_LEN) },
                            label = { Text("Terms of Service URL (https://...)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            isError = !RemoteConfigConstants.isSafeHttpsUrl(termsUrl),
                            modifier = Modifier.fillMaxWidth().testTag("admin_terms_url")
                        )
                    }

                    // 3. Available & Default Voices
                    AdminSectionCard(title = "Voices (Available & Default)") {
                        Text(
                            "Select which cloud voices appear to users:",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            CloudAssistantConstants.CLOUD_VOICES.forEach { voice ->
                                val selected = voice in availableVoices
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) availableVoices - voice else availableVoices + voice
                                        if (next.isNotEmpty()) {
                                            availableVoices = next
                                            if (defaultVoice !in next) defaultVoice = next.first()
                                        }
                                    },
                                    label = { Text(voice) },
                                    modifier = Modifier.testTag("admin_avail_voice_$voice")
                                )
                            }
                        }
                        Text(
                            "Default voice:",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            availableVoices.toList().sortedBy {
                                CloudAssistantConstants.CLOUD_VOICES.indexOf(it)
                            }.forEach { voice ->
                                FilterChip(
                                    selected = defaultVoice == voice,
                                    onClick = { defaultVoice = voice },
                                    label = { Text(voice) },
                                    modifier = Modifier.testTag("admin_default_voice_$voice")
                                )
                            }
                        }
                    }

                    // 4. Assistant System Instructions
                    AdminSectionCard(title = "Assistant Instructions & Quotas") {
                        OutlinedTextField(
                            value = assistantInstructions,
                            onValueChange = {
                                assistantInstructions = it.take(RemoteConfigConstants.MAX_INSTRUCTIONS_LEN)
                            },
                            label = {
                                Text("System Instruction (${assistantInstructions.length}/${RemoteConfigConstants.MAX_INSTRUCTIONS_LEN})")
                            },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("admin_instructions_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = dailyLimitInput,
                                onValueChange = { dailyLimitInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("Daily AI Cap") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("admin_daily_limit")
                            )
                            OutlinedTextField(
                                value = maxPromptInput,
                                onValueChange = { maxPromptInput = it.filter(Char::isDigit).take(4) },
                                label = { Text("Max Prompt") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("admin_max_prompt")
                            )
                        }
                    }

                    // 5. Feature Switches
                    AdminSectionCard(title = "Feature On/Off Switches") {
                        AdminSwitchRow("Cloud AI Assistant", cloudAiEnabled) { cloudAiEnabled = it }
                        AdminSwitchRow("Voice Assistant & Live Sessions", voiceEnabled) { voiceEnabled = it }
                        AdminSwitchRow("AI Image & Video Studio", creativeStudioEnabled) { creativeStudioEnabled = it }
                        AdminSwitchRow("Neural Lens (Photo Scan)", neuralLensEnabled) { neuralLensEnabled = it }
                        AdminSwitchRow("BYOK Mode (User API Keys)", byokModeEnabled) { byokModeEnabled = it }
                        AdminSwitchRow(
                            label = "Enable Billing & INR Pricing (₹5/day, ₹30/wk)",
                            checked = billingEnabled,
                            testTag = "admin_billing_enabled_switch"
                        ) { billingEnabled = it }
                        Text(
                            text = if (billingEnabled) {
                                "Paid mode ON: shows ₹5/day & ₹30/week pricing sheet and entitlement hooks."
                            } else {
                                "Free Beta mode ON: all features unlocked for everyone while usage meters keep tracking."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    // 6. Maintenance Mode & Minimum App Version
                    AdminSectionCard(title = "Maintenance & Minimum App Version") {
                        AdminSwitchRow("Maintenance Mode (admins bypass)", maintenanceMode) {
                            maintenanceMode = it
                        }
                        OutlinedTextField(
                            value = maintenanceMessage,
                            onValueChange = { maintenanceMessage = it.take(RemoteConfigConstants.MAX_MAINTENANCE_MSG_LEN) },
                            label = { Text("Maintenance message") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_maintenance_msg")
                        )
                        OutlinedTextField(
                            value = minVersionInput,
                            onValueChange = { minVersionInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("Minimum App Version Code (current: ${com.example.BuildConfig.VERSION_CODE})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("admin_min_version")
                        )
                    }

                    feedback?.let { (ok, msg) ->
                        val bg = if (ok) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        val fg = if (ok) Color(0xFF1B5E20) else Color(0xFFB71C1C)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .padding(12.dp)
                        ) {
                            if (ok) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = fg)
                        }
                    }

                    // Save & Reset actions
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (!RemoteConfigConstants.isSafeHttpsUrl(privacyUrl) ||
                                !RemoteConfigConstants.isSafeHttpsUrl(termsUrl)
                            ) {
                                feedback = false to "Terms and Privacy URLs must start with https:// or be empty."
                                return@Button
                            }
                            if (assistantInstructions.trim().length < RemoteConfigConstants.MIN_INSTRUCTIONS_LEN) {
                                feedback = false to "Assistant instructions must be at least ${RemoteConfigConstants.MIN_INSTRUCTIONS_LEN} characters."
                                return@Button
                            }
                            val nextCfg = RemoteAppConfig(
                                welcomeTitle = welcomeTitle,
                                welcomeSubtitle = welcomeSubtitle,
                                announcementEnabled = announcementEnabled,
                                announcementBanner = announcementBanner,
                                termsUrl = termsUrl,
                                privacyUrl = privacyUrl,
                                availableVoices = availableVoices.toList(),
                                defaultVoice = defaultVoice,
                                assistantInstructions = assistantInstructions,
                                cloudAiEnabled = cloudAiEnabled,
                                voiceEnabled = voiceEnabled,
                                creativeStudioEnabled = creativeStudioEnabled,
                                neuralLensEnabled = neuralLensEnabled,
                                byokModeEnabled = byokModeEnabled,
                                billingEnabled = billingEnabled,
                                maintenanceMode = maintenanceMode,
                                maintenanceMessage = maintenanceMessage,
                                minAppVersionCode = minVersionInput.toIntOrNull() ?: 1,
                                dailyAiLimit = dailyLimitInput.toIntOrNull() ?: CloudAssistantConstants.DAILY_AI_LIMIT,
                                maxPromptLength = maxPromptInput.toIntOrNull() ?: 4000
                            ).sanitized()
                            isSaving = true
                            feedback = null
                            scope.launch {
                                val res = remoteRepo.saveRemoteConfig(nextCfg)
                                isSaving = false
                                feedback = res.fold(
                                    onSuccess = { true to "Published live to all users via Firestore." },
                                    onFailure = { false to (it.message ?: "Failed to publish settings.") }
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = scheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish Remote Settings Live")
                        }
                    }

                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = { applyConfigToDraft(RemoteAppConfig.DEFAULT) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_reset_defaults_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Load Safe Defaults (Draft)")
                    }

                    // 7. Admin Problem Reports Triage
                    AdminSectionCard(title = "Problem Reports (${reports.size})") {
                        if (reports.isEmpty()) {
                            Text(
                                "No open user reports right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        } else {
                            reports.take(20).forEach { rep ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(scheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(rep.category, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(
                                            onClick = {
                                                val nextStatus = if (rep.status == "resolved") "open" else "resolved"
                                                scope.launch { remoteRepo.updateReportStatus(rep.id, nextStatus) }
                                            }
                                        ) {
                                            Text(if (rep.status == "resolved") "Resolved" else "Mark Resolved")
                                        }
                                    }
                                    Text(rep.message, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                                    Text(
                                        "App v${rep.appVersion} • Status: ${rep.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface
        )
        content()
    }
}

@Composable
private fun AdminSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
