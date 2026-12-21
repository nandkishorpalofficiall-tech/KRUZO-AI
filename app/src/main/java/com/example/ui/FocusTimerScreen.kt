package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FocusStats
import com.example.data.KruzoConfig
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import java.util.Locale

private val focusPresets = listOf(
    "Sprint" to 15,
    "Pomodoro" to 25,
    "Deep Work" to 50,
    "Break" to 5
)

@Composable
fun FocusTimerScreen(
    cfg: KruzoConfig,
    stats: FocusStats,
    activeTarget: Triple<String, String, String>?,
    onCompleteSession: (Int) -> Unit,
    onCompleteTargetStep: () -> Unit,
    onClearTarget: () -> Unit,
    onSpeakCue: (String) -> Unit,
    onRunDailyBrief: () -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                isRunning = false
                onCompleteSession(selectedMinutes)
                if (cfg.hapticFeedback) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                val cue = if (activeTarget != null) {
                    "Focus sprint complete for ${activeTarget.third}. Great momentum!"
                } else {
                    "Focus session complete. Great work, ${cfg.userName}!"
                }
                onSpeakCue(cue)
                Toast.makeText(context, "Session logged (+$selectedMinutes min)", Toast.LENGTH_LONG).show()
            }
        }
    }

    val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
    val progress = remainingSeconds.toFloat() / totalSeconds.toFloat()
    val mm = remainingSeconds / 60
    val ss = remainingSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mm, ss)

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
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("focus_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Focus Studio", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${stats.completedSessions} sessions • ${stats.totalMinutes} total min",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (activeTarget != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.primary.copy(alpha = 0.14f))
                        .border(1.dp, p.primary.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("LOCKED ON GOAL STEP", color = p.secondary, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                        Text(activeTarget.third, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = {
                        onCompleteTargetStep()
                        Toast.makeText(context, "Goal step marked done!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Rounded.Check, contentDescription = "Mark step done", tint = StatusGreen)
                    }
                    IconButton(onClick = onClearTarget) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear target", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Glowing Countdown Ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(240.dp)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    drawCircle(
                        color = Color(0xFF1D1D30),
                        radius = (size.minDimension - stroke) / 2f,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(p.primary, p.secondary, p.primary)),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatted,
                        color = TextPrimary,
                        fontFamily = JetBrainsMono,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isRunning) "DEEP FOCUS ACTIVE" else "READY TO START",
                        color = if (isRunning) p.secondary else TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val next = !isRunning
                        isRunning = next
                        if (next && remainingSeconds == selectedMinutes * 60) {
                            onSpeakCue("Starting $selectedMinutes minute focus session.")
                        }
                        if (next && remainingSeconds == 0) {
                            remainingSeconds = selectedMinutes * 60
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("focus_start_pause_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start Focus", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        isRunning = false
                        remainingSeconds = selectedMinutes * 60
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("focus_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = TextPrimary)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Presets
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                focusPresets.forEach { (label, mins) ->
                    val active = selectedMinutes == mins
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) p.cardTint else CardDark)
                            .border(1.dp, if (active) p.primary else CardBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                isRunning = false
                                selectedMinutes = mins
                                remainingSeconds = mins * 60
                            }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${mins}m", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(label, color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Custom Duration • $selectedMinutes min",
                color = TextMuted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth()
            )
            Slider(
                value = selectedMinutes.toFloat(),
                onValueChange = {
                    val m = it.toInt().coerceIn(5, 90)
                    selectedMinutes = m
                    if (!isRunning) remainingSeconds = m * 60
                },
                valueRange = 5f..90f,
                colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary)
            )

            Spacer(Modifier.height(14.dp))

            // Daily Brief Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_daily_brief_button")
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .clickable {
                        onRunDailyBrief()
                        Toast.makeText(context, "Playing your Daily Brief", Toast.LENGTH_SHORT).show()
                    }
                    .padding(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.primary.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = p.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Speak My Daily Brief", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Time, battery, active goals, habits & focus progress",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
