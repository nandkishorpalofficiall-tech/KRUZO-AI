package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.AccountUiState
import com.example.firebase.CloudAiResult
import com.example.firebase.CloudAssistantConstants
import com.example.firebase.RemoteAppConfig
import com.example.firebase.RemoteConfigConstants

/**
 * Full Account, Privacy, Cloud Voice & Safety screen backed by AuthAccountViewModel.
 * Adapts to both light and dark Material 3 color schemes.
 */
@Composable
fun AccountSettingsScreen(
    accountVm: AuthAccountViewModel,
    remoteConfig: RemoteAppConfig = RemoteAppConfig.DEFAULT,
    isVerifiedAdmin: Boolean = false,
    isDarkTheme: Boolean,
    onToggleLightDark: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onOpenAdmin: () -> Unit = {},
    onSpeakReply: (String) -> Unit,
    onSignedOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    val profile by accountVm.profile.collectAsState()
    val usageToday by accountVm.todayUsage.collectAsState()
    val transcripts by accountVm.transcripts.collectAsState()
    val actionState by accountVm.actionState.collectAsState()
    val assistantResult by accountVm.assistantState.collectAsState()
    val assistantLoading by accountVm.assistantLoading.collectAsState()
    val exportedJson by accountVm.exportedJson.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var quickPrompt by remember { mutableStateOf("") }

    // Feedback toasts for actions
    LaunchedEffect(actionState) {
        when (val s = actionState) {
            is AccountUiState.Success -> {
                Toast.makeText(context, s.message, Toast.LENGTH_SHORT).show()
                accountVm.clearActionState()
            }
            is AccountUiState.Error -> {
                Toast.makeText(context, s.message, Toast.LENGTH_LONG).show()
                accountVm.clearActionState()
            }
            else -> Unit
        }
    }

    // Launch share sheet once JSON export is ready
    LaunchedEffect(exportedJson) {
        val json = exportedJson ?: return@LaunchedEffect
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "Kruzo AI Data Export")
            putExtra(Intent.EXTRA_TEXT, json)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Export my data"))
        } catch (_: Exception) {
            Toast.makeText(context, "No app available to share JSON export.", Toast.LENGTH_SHORT).show()
        }
        accountVm.consumeExportedJson()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("account_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground
                        )
                    }
                    Text(
                        text = "Account & Privacy",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleLightDark,
                        modifier = Modifier.testTag("account_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                            tint = scheme.primary
                        )
                    }
                }

                HorizontalDivider(color = scheme.outline.copy(alpha = 0.35f))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // AI disclosure banner
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.primaryContainer.copy(alpha = 0.65f))
                            .border(1.dp, scheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = CloudAssistantConstants.AI_DISCLOSURE_TEXT,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onPrimaryContainer
                        )
                    }

                    // Profile Card
                    val prof = profile
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(scheme.surface)
                            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prof?.displayName?.ifBlank { "Signed-in User" } ?: "Loading...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = prof?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                if (prof != null) {
                                    Text(
                                        text = "Age: ${prof.ageBracket} • Consent v${prof.consentVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        val dailyLimit = remoteConfig.dailyAiLimit
                        val progress = (usageToday.toFloat() / dailyLimit.toFloat())
                            .coerceIn(0f, 1f)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Daily cloud AI usage (UTC)",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "$usageToday / $dailyLimit",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (usageToday >= dailyLimit) {
                                    Color(0xFFE53935)
                                } else {
                                    scheme.primary
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    // Voice Picker (Kore, Puck, Zephyr, Charon, Aoede)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(scheme.surface)
                            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Assistant Voice",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Saved to your account settings in Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            val liveVoices = remoteConfig.availableVoices
                            val selectedVoice = prof?.preferredVoice
                                ?.takeIf { it in liveVoices }
                                ?: remoteConfig.defaultVoice
                            liveVoices.forEach { voice ->
                                FilterChip(
                                    selected = selectedVoice == voice,
                                    onClick = { accountVm.selectCloudVoice(voice, liveVoices) },
                                    label = { Text(voice) },
                                    modifier = Modifier.testTag("cloud_voice_$voice")
                                )
                            }
                        }
                    }

                    // Quick Cloud Voice Assistant Ask (Firebase AI Logic, no API key)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(scheme.surface)
                            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Cloud AI Check (Firebase AI Logic)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Talks naturally like a phone call. Protected by App Check, safety filters, and the 50/day cap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = quickPrompt,
                                onValueChange = { quickPrompt = it },
                                placeholder = { Text("Ask something...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloud_ai_prompt_input")
                            )
                            IconButton(
                                onClick = {
                                    val text = quickPrompt.trim()
                                    if (text.isNotEmpty() && !assistantLoading) {
                                        quickPrompt = ""
                                        accountVm.askCloudAssistant(text, remoteConfig) { reply ->
                                            onSpeakReply(reply)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("cloud_ai_send_button")
                            ) {
                                if (assistantLoading) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send to Cloud AI",
                                        tint = scheme.primary
                                    )
                                }
                            }
                        }

                        assistantResult?.let { result ->
                            Spacer(Modifier.height(10.dp))
                            val (bgColor, txtColor, message) = when (result) {
                                is CloudAiResult.Success -> Triple(
                                    scheme.primaryContainer.copy(alpha = 0.5f),
                                    scheme.onPrimaryContainer,
                                    result.text
                                )
                                is CloudAiResult.LimitReached -> Triple(
                                    Color(0xFFFFF3E0),
                                    Color(0xFFE65100),
                                    "You've used all ${result.limit} cloud AI requests for today (UTC). Come back tomorrow for a fresh limit!"
                                )
                                is CloudAiResult.Refused -> Triple(
                                    Color(0xFFFFEBEE),
                                    Color(0xFFB71C1C),
                                    result.message
                                )
                                is CloudAiResult.Error -> Triple(
                                    Color(0xFFFFEBEE),
                                    Color(0xFFB71C1C),
                                    result.message
                                )
                            }
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = txtColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgColor)
                                    .padding(12.dp)
                            )
                        }
                    }

                    // Opt-in History Toggle
                    val saveHistory = prof?.saveHistoryEnabled == true
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(scheme.surface)
                            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save chat history",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = "Off by default. Saves text transcripts only — raw audio is never stored. (${transcripts.size} saved)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = saveHistory,
                                onCheckedChange = { accountVm.setSaveHistoryEnabled(it) },
                                modifier = Modifier.testTag("toggle_save_history")
                            )
                        }
                        if (transcripts.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = { showClearHistoryDialog = true },
                                modifier = Modifier.testTag("clear_transcripts_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Clear saved transcripts (${transcripts.size})")
                            }
                        }
                    }

                    // Verified-admin-only Remote Control entry
                    if (isVerifiedAdmin) {
                        AccountActionRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = "Admin Remote Control",
                            subtitle = "Live banners, voices, feature switches, maintenance & reports",
                            testTag = "account_admin_row",
                            onClick = onOpenAdmin
                        )
                    }

                    // Legal, Support & Data Actions
                    AccountActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = if (RemoteConfigConstants.isSafeHttpsUrl(remoteConfig.privacyUrl) && remoteConfig.privacyUrl.isNotBlank()) {
                            "In-app & online policy available"
                        } else {
                            "What we collect, store, and how to delete it"
                        },
                        testTag = "account_privacy_row",
                        onClick = onOpenPrivacyPolicy
                    )
                    AccountActionRow(
                        icon = Icons.Rounded.Gavel,
                        title = "Terms of Service",
                        subtitle = if (RemoteConfigConstants.isSafeHttpsUrl(remoteConfig.termsUrl) && remoteConfig.termsUrl.isNotBlank()) {
                            "In-app & online terms available"
                        } else {
                            "Acceptable use, AI disclaimer, and daily limits"
                        },
                        testTag = "account_terms_row",
                        onClick = onOpenTermsOfService
                    )
                    AccountActionRow(
                        icon = Icons.Rounded.BugReport,
                        title = "Report a problem",
                        subtitle = "Bugs, wrong answers, or harmful/inappropriate AI outputs",
                        testTag = "account_report_row",
                        onClick = { showReportDialog = true }
                    )
                    AccountActionRow(
                        icon = Icons.Rounded.Email,
                        title = "Contact support",
                        subtitle = CloudAssistantConstants.SUPPORT_EMAIL_PLACEHOLDER,
                        testTag = "account_support_row",
                        onClick = {
                            val email = CloudAssistantConstants.SUPPORT_EMAIL_PLACEHOLDER
                            if (email.startsWith("[")) {
                                Toast.makeText(
                                    context,
                                    "Replace [CONTACT_EMAIL] before publishing support email.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                val intent = Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri())
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Email us at $email", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Rounded.Download,
                        title = "Export my data",
                        subtitle = "Download or share your Firestore data as JSON",
                        testTag = "account_export_row",
                        onClick = { accountVm.exportMyData() }
                    )

                    Spacer(Modifier.height(4.dp))

                    // Log out button
                    OutlinedButton(
                        onClick = {
                            accountVm.signOut(context, onSignedOut)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("account_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Log out")
                    }

                    // Danger Zone: Delete account & all data
                    Button(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC62828),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("account_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Delete my account and all data")
                    }

                    if (actionState is AccountUiState.Loading) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showReportDialog) {
        ReportProblemDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { category, message ->
                showReportDialog = false
                accountVm.submitProblemReport(category, message)
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear saved transcripts?") },
            text = { Text("This deletes all text transcripts stored in Firestore under your account. Your profile and settings stay intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryDialog = false
                        accountVm.clearSavedTranscripts()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    Text("Clear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = Color(0xFFC62828)
                )
            },
            title = { Text("Delete account and all data?") },
            text = {
                Text(
                    "This permanently deletes your Firebase Authentication account, all Firestore data (profile, saved transcripts, daily usage counters, and problem reports), and local device data (notes, study logs, cached media, and encrypted BYOK keys). This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        accountVm.deleteAccount(context, onAccountDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete forever", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.primary.copy(alpha = 0.12f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReportProblemDialog(
    onDismiss: () -> Unit,
    onSubmit: (category: String, message: String) -> Unit
) {
    var category by remember { mutableStateOf(CloudAssistantConstants.REPORT_CATEGORIES.first()) }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
        title = { Text("Report a problem") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose a category and tell us what happened. Reports are saved to Firestore under your account.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    CloudAssistantConstants.REPORT_CATEGORIES.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(2000) },
                    label = { Text("Describe the issue") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, message) },
                enabled = message.trim().length >= 5,
                modifier = Modifier.testTag("report_submit_button")
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
