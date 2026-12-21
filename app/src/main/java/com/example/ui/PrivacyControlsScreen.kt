package com.example.ui

import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExamTrack
import com.example.data.KruzoConfig
import com.example.data.StudyLanguage
import com.example.data.StudyState
import com.example.data.formatQuietHour
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun PrivacyControlsScreen(
    cfg: KruzoConfig,
    study: StudyState,
    onSetExamTrack: (ExamTrack) -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onSaveQuietHours: (Int, Int, Int) -> Unit,
    onWipeAllData: () -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    var quietStart by remember(study.quietHoursStartHour) { mutableIntStateOf(study.quietHoursStartHour) }
    var quietEnd by remember(study.quietHoursEndHour) { mutableIntStateOf(study.quietHoursEndHour) }
    var reminderHour by remember(study.dailyReminderHour) { mutableIntStateOf(study.dailyReminderHour) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text("Trust & Privacy Controls", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            }

            Spacer(Modifier.height(10.dp))

            // DPDP Act India notice
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(StatusGreen.copy(alpha = 0.10f))
                    .border(1.dp, StatusGreen.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Built for Privacy & Control", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your study streaks, notes, goals, and optional local keys stay on this device. Account sign-in, consent settings, daily AI quota, optional opt-in transcripts, and problem reports are stored per user in Firebase Firestore. Raw audio is never saved to Firestore.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Verified Android Trust & Security Protections
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Verified App Protections", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                listOf(
                    "HTTPS-only network traffic (cleartext disabled in manifest)",
                    "Zero broad storage permissions (uses Photo Picker)",
                    "Auto-backup disabled; optional local keys use Android Keystore",
                    "Firebase App Check & user-scoped Firestore access rules",
                    "No ads, no tracking SDKs, no dynamic code loading",
                    "Opt-in mic & overlay permissions with clear explanations"
                ).forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(line, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Exam Track", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                ExamTrack.entries.forEach { t ->
                    FilterChip(
                        selected = study.examTrack == t,
                        onClick = { onSetExamTrack(t) },
                        label = { Text(t.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Language (Hinglish-first)", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                StudyLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = study.language == lang,
                        onClick = { onSetLanguage(lang) },
                        label = { Text(lang.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Low-Data / Lite Performance Mode",
                subtitle = "Reduces heavy animations & compresses doubt photos for budget phones",
                checked = study.lowDataMode,
                accent = p.primary,
                testTag = "toggle_low_data"
            ) { onToggle("low_data", it) }

            Spacer(Modifier.height(8.dp))

            ToggleRow(
                title = "Hide Rank in Aapka Asar",
                subtitle = "Keep your daily surprise card 100% rank-free",
                checked = study.hideRank,
                accent = p.primary,
                testTag = "toggle_hide_rank"
            ) { onToggle("hide_rank", it) }

            Spacer(Modifier.height(8.dp))

            ToggleRow(
                title = "Gentle Study Reminders",
                subtitle = "No guilt notifications or fake urgency ever",
                checked = study.notificationsEnabled,
                accent = p.primary,
                testTag = "toggle_study_notifications"
            ) { onToggle("notifications", it) }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Quiet Hours & Reminder Window", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Quiet Start: ${formatQuietHour(quietStart)}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = quietStart.toFloat(),
                    onValueChange = { quietStart = it.toInt() },
                    valueRange = 19f..23f,
                    colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
                )
                Text("Quiet End: ${formatQuietHour(quietEnd)}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = quietEnd.toFloat(),
                    onValueChange = { quietEnd = it.toInt() },
                    valueRange = 5f..10f,
                    colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
                )
                Text("Daily Plan Reminder: ${formatQuietHour(reminderHour)}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = reminderHour.toFloat(),
                    onValueChange = { reminderHour = it.toInt() },
                    valueRange = 6f..21f,
                    colors = SliderDefaults.colors(thumbColor = p.secondary, activeTrackColor = p.secondary)
                )
                Button(
                    onClick = {
                        onSaveQuietHours(quietStart, quietEnd, reminderHour)
                        Toast.makeText(context, "Quiet hours saved", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Schedule", color = Color.White)
                }
            }

            Spacer(Modifier.height(20.dp))

            // DPDP One-Tap Delete All Data
            Button(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = StatusRed.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, StatusRed.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .testTag("dpdp_delete_all_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = StatusRed)
                Spacer(Modifier.width(8.dp))
                Text("Delete All Local Device Data", color = StatusRed, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CardDark,
            title = { Text("Delete all data?", color = TextPrimary) },
            text = {
                Text(
                    "Yeh action aapke local study streaks, quiz history, notes, goals, chat memory aur encrypted API keys permanently delete kar dega.",
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onWipeAllData()
                        Toast.makeText(context, "All data deleted permanently.", Toast.LENGTH_LONG).show()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("dpdp_confirm_delete_button")
                ) {
                    Text("Delete Everything", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
