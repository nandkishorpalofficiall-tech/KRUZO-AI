package com.example.ui

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KruzoConfig
import com.example.data.VoiceGender
import com.example.data.VoicePackState
import com.example.data.VoiceTone
import com.example.data.VoiceType
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VoiceStudioScreen(
    cfg: KruzoConfig,
    activeVoiceLabel: String = "Natural Voice Ready",
    activeVoiceIsNeural: Boolean = false,
    voicePackState: VoicePackState = VoicePackState(),
    onRefreshVoicePack: (KruzoConfig) -> Unit = {},
    onDownloadVoicePack: (KruzoConfig) -> Unit = {},
    onCancelVoicePack: () -> Unit = {},
    onPreviewVoice: (
        rate: Float,
        pitch: Float,
        gender: VoiceGender,
        voiceName: String,
        warmth: Float,
        tone: VoiceTone,
        sample: String
    ) -> Unit,
    onSave: (
        rate: Float,
        pitch: Float,
        autoSpeak: Boolean,
        gender: VoiceGender,
        voiceName: String,
        warmth: Float,
        tone: VoiceTone
    ) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    val initialType = remember(cfg.geminiVoiceName, cfg.voiceGender) {
        VoiceType.fromGeminiName(cfg.geminiVoiceName, cfg.voiceGender)
            .let { if (it.gender == cfg.voiceGender) it else VoiceType.fromGeminiName(cfg.voiceGender.defaultGeminiVoice, cfg.voiceGender) }
    }
    var rate by remember(cfg.ttsRate) { mutableFloatStateOf(cfg.ttsRate.coerceIn(0.75f, 1.30f)) }
    var pitch by remember(cfg.ttsPitch) { mutableFloatStateOf(cfg.ttsPitch.coerceIn(0.88f, 1.12f)) }
    var warmth by remember(cfg.voiceWarmth) { mutableFloatStateOf(cfg.voiceWarmth.coerceIn(0f, 1f)) }
    var gender by remember(cfg.voiceGender) { mutableStateOf(cfg.voiceGender) }
    var voiceType by remember(initialType) { mutableStateOf(initialType) }
    var tone by remember(cfg.voiceTone) { mutableStateOf(cfg.voiceTone) }
    var autoSpeak by remember(cfg.autoSpeakReplies) { mutableStateOf(cfg.autoSpeakReplies) }

    val availableVoices = remember(gender) { VoiceType.forGender(gender) }
    val workingCfg = remember(cfg, rate, pitch, warmth, gender, voiceType, tone) {
        cfg.copy(
            ttsRate = rate,
            ttsPitch = pitch,
            voiceWarmth = warmth,
            voiceGender = gender,
            geminiVoiceName = voiceType.geminiName,
            voiceTone = tone
        )
    }

    LaunchedEffect(voiceType, tone, (warmth * 10).toInt(), cfg.userName) {
        onRefreshVoicePack(workingCfg)
    }

    fun openAndroidTtsSettings() {
        runCatching {
            context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
        }.onFailure {
            Toast.makeText(context, "Open Settings > System > Text-to-speech", Toast.LENGTH_LONG).show()
        }
    }

    fun previewCurrent(sample: String? = null) {
        val text = sample ?: "Hey ${cfg.userName}! I'm ${voiceType.label}. How's this voice feeling?"
        onPreviewVoice(rate, pitch, gender, voiceType.geminiName, warmth, tone, text)
    }

    val warmthLabel = when {
        warmth >= 0.78f -> "Extra Warm"
        warmth >= 0.56f -> "Warm"
        warmth >= 0.36f -> "Balanced"
        else -> "Bright & Crisp"
    }

    val pitchLabel = when {
        pitch <= 0.94f -> "Deeper"
        pitch >= 1.05f -> "Lighter"
        else -> "Natural"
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
                .padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    "Voice Studio",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        rate = 0.96f
                        pitch = 1.00f
                        warmth = 0.65f
                        tone = VoiceTone.PHONE_CALL
                        val defaultVoice = VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender)
                        voiceType = defaultVoice
                        onPreviewVoice(
                            rate,
                            pitch,
                            gender,
                            defaultVoice.geminiName,
                            warmth,
                            tone,
                            "Hey ${cfg.userName}, I'm back to your natural warm tone. Much better, right?"
                        )
                    },
                    modifier = Modifier.testTag("voice_reset_button")
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = p.primary)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Active Voice Engine Quality Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_hd_status_card")
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (activeVoiceIsNeural) StatusGreen.copy(alpha = 0.12f) else CardDark)
                    .border(
                        1.dp,
                        if (activeVoiceIsNeural) StatusGreen.copy(alpha = 0.45f) else p.primary.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { openAndroidTtsSettings() }
                    .padding(14.dp)
            ) {
                Icon(
                    imageVector = if (activeVoiceIsNeural) Icons.Rounded.AutoAwesome else Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = if (activeVoiceIsNeural) StatusGreen else p.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = activeVoiceLabel,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (activeVoiceIsNeural) {
                            "Clips cache locally for offline replay • Tap for phone voices"
                        } else {
                            "Tap to pick Google HD Natural voice (en-IN / hi-IN) offline"
                        },
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // One-tap Offline Voice Pack Pre-Cache Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_voice_pack_card")
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(
                        1.dp,
                        if (voicePackState.isComplete) StatusGreen.copy(alpha = 0.5f) else p.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (voicePackState.isComplete) Icons.Rounded.CloudDone else Icons.Rounded.Download,
                        contentDescription = null,
                        tint = if (voicePackState.isComplete) StatusGreen else p.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Offline Voice Pack (${voiceType.label})",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = voicePackState.statusMessage.ifBlank {
                                "Saves greetings, briefs, quiz feedback & live-session fallback offline"
                            },
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (voicePackState.isDownloading) {
                        IconButton(
                            onClick = onCancelVoicePack,
                            modifier = Modifier.testTag("voice_pack_cancel_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = TextMuted)
                        }
                    } else {
                        Button(
                            onClick = { onDownloadVoicePack(workingCfg) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (voicePackState.isComplete) StatusGreen.copy(alpha = 0.2f) else p.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("voice_pack_download_button")
                        ) {
                            Text(
                                text = if (voicePackState.isComplete) "Saved ✓" else if (voicePackState.cachedCount > 0) "Resume" else "Download",
                                color = if (voicePackState.isComplete) StatusGreen else Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                if (voicePackState.isDownloading || voicePackState.cachedCount > 0) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { voicePackState.progress },
                        color = if (voicePackState.isComplete) StatusGreen else p.primary,
                        trackColor = CardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${voicePackState.cachedCount} / ${voicePackState.totalCount} clips saved • Uncached commands prompt to start a live session",
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Female / Male switch
            Text("Voice Gender", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VoiceGender.entries.forEach { option ->
                    val selected = gender == option
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("voice_gender_${option.name.lowercase()}")
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) p.primary.copy(alpha = 0.22f) else CardDark)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) p.primary else CardBorder,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                gender = option
                                val nextVoice = VoiceType.fromGeminiName(option.defaultGeminiVoice, option)
                                voiceType = nextVoice
                                onPreviewVoice(
                                    rate,
                                    pitch,
                                    option,
                                    nextVoice.geminiName,
                                    warmth,
                                    tone,
                                    "Hey ${cfg.userName}! I'm ${nextVoice.label}. Ready to tackle today's plan?"
                                )
                            }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (option == VoiceGender.FEMALE) Icons.Rounded.Face3 else Icons.Rounded.Face,
                            contentDescription = option.label,
                            tint = if (selected) p.primary else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                option.label,
                                color = if (selected) TextPrimary else TextMuted,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Default: ${option.defaultGeminiVoice}",
                                color = if (selected) p.primary else TextMuted.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Voice Type Picker (distinct Google AI Studio voices)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Voice Type",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${voiceType.label} • ${voiceType.vibe}",
                    color = p.primary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                availableVoices.forEach { option ->
                    val selected = voiceType == option
                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("voice_type_${option.geminiName.lowercase()}")
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) p.primary.copy(alpha = 0.20f) else CardDark)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) p.primary else CardBorder,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                voiceType = option
                                onPreviewVoice(
                                    rate,
                                    pitch,
                                    gender,
                                    option.geminiName,
                                    warmth,
                                    tone,
                                    "Hi ${cfg.userName}, this is ${option.label}. ${option.vibe}."
                                )
                            }
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (selected) p.primary else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            option.label,
                            color = if (selected) TextPrimary else TextMuted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        )
                        Text(
                            option.vibe,
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Speaking Style / Tone
            Text("Speaking Style", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                VoiceTone.entries.forEach { option ->
                    val selected = tone == option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_tone_${option.name.lowercase()}")
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) p.secondary.copy(alpha = 0.22f) else CardDark)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) p.secondary else CardBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                tone = option
                                onPreviewVoice(
                                    rate,
                                    pitch,
                                    gender,
                                    voiceType.geminiName,
                                    warmth,
                                    option,
                                    "Hey ${cfg.userName}, trying ${option.label} mode. Sounds good?"
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            option.label,
                            color = if (selected) TextPrimary else TextMuted,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            option.subtitle,
                            color = TextMuted.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Quick Warmth/Pitch Presets
            Text("Quick Presets", color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                data class Preset(
                    val label: String,
                    val rate: Float,
                    val pitch: Float,
                    val warmth: Float,
                    val tone: VoiceTone
                )
                val presets = listOf(
                    Preset("Natural", 0.96f, 1.00f, 0.65f, VoiceTone.PHONE_CALL),
                    Preset("Warm", 0.92f, 0.97f, 0.88f, VoiceTone.WARM),
                    Preset("Crisp", 1.05f, 1.02f, 0.28f, VoiceTone.LIVELY)
                )
                presets.forEach { preset ->
                    val isActive = abs(rate - preset.rate) < 0.02f &&
                        abs(pitch - preset.pitch) < 0.02f &&
                        abs(warmth - preset.warmth) < 0.06f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("voice_preset_${preset.label.lowercase()}")
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) p.primary.copy(alpha = 0.22f) else CardDark)
                            .border(
                                1.dp,
                                if (isActive) p.primary else CardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                rate = preset.rate
                                pitch = preset.pitch
                                warmth = preset.warmth
                                tone = preset.tone
                                onPreviewVoice(
                                    preset.rate,
                                    preset.pitch,
                                    gender,
                                    voiceType.geminiName,
                                    preset.warmth,
                                    preset.tone,
                                    "Hey ${cfg.userName}, how's this ${preset.label.lowercase()} tone? Pretty natural, right?"
                                )
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            preset.label,
                            color = if (isActive) TextPrimary else TextMuted,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Fine-Tune Warmth, Pitch & Speed Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Warmth", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$warmthLabel • ${(warmth * 100).roundToInt()}%",
                        color = p.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    "Bright & clear on the left, cozy & deeper on the right",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = warmth,
                    onValueChange = { warmth = it },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("voice_warmth_slider"),
                    colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pitch", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$pitchLabel • ${String.format(Locale.US, "%.2f", pitch)}",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    "Calibrated to a natural human range so it won't sound robotic",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    valueRange = 0.88f..1.12f,
                    modifier = Modifier.testTag("voice_pitch_slider"),
                    colors = SliderDefaults.colors(thumbColor = p.secondary, activeTrackColor = p.secondary)
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Speed", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        String.format(Locale.US, "%.2fx", rate),
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Slider(
                    value = rate,
                    onValueChange = { rate = it },
                    valueRange = 0.75f..1.30f,
                    modifier = Modifier.testTag("voice_speed_slider"),
                    colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
                )
            }

            Spacer(Modifier.height(16.dp))

            ToggleRow(
                title = "Auto-Speak AI Replies",
                subtitle = "Read responses aloud naturally with no emojis or markdown noise",
                checked = autoSpeak,
                accent = p.primary,
                testTag = "voice_auto_speak_toggle"
            ) { autoSpeak = it }

            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        previewCurrent(
                            "Hey ${cfg.userName}! It's ${voiceType.label}. Want to kick off today's plan? I've got you covered."
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("voice_test_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Test Voice")
                }

                Button(
                    onClick = {
                        onSave(rate, pitch, autoSpeak, gender, voiceType.geminiName, warmth, tone)
                        Toast.makeText(
                            context,
                            "${voiceType.label} (${tone.label}) saved",
                            Toast.LENGTH_SHORT
                        ).show()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("voice_save_button")
                ) {
                    Text("Save", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Active Google AI Studio voice: ${voiceType.label} (${gender.label}) in ${tone.label} style. Spoken clips cache locally so they replay offline in the real studio voice when online-generated with your Gemini key; brand-new uncached offline text uses your phone's local voice with the same warmth and pitch tuning.",
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
