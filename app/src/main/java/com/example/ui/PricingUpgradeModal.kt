package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DAILY_FREE_EXPORTS
import com.example.data.DAILY_FREE_VOICE_MINUTES
import com.example.data.INR_PRICING_PLANS
import com.example.data.PricingPlan
import com.example.data.StudyState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PricingUpgradeSheet(
    study: StudyState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPlanId by remember { mutableStateOf("weekly_pass") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val voiceMins = study.effectiveVoiceSecondsToday / 60f
    val voiceLabel = if (voiceMins < 1f && study.effectiveVoiceSecondsToday > 0) {
        "${study.effectiveVoiceSecondsToday}s / ${DAILY_FREE_VOICE_MINUTES}m"
    } else {
        "${voiceMins.toInt()} / ${DAILY_FREE_VOICE_MINUTES} min"
    }
    val selectedPlan = INR_PRICING_PLANS.firstOrNull { it.id == selectedPlanId } ?: INR_PRICING_PLANS[1]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .testTag("pricing_upgrade_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AccentCyan.copy(alpha = 0.25f), AccentEmerald.copy(alpha = 0.20f))
                            )
                        )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Kruzo AI Pro (India)",
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Free access with limits • Full unlock ₹5/day or ₹30/week • More soon",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("pricing_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close pricing", tint = TextMuted)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Daily Usage Summary inside upgrade sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "TODAY'S FREE USAGE",
                    color = AccentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(8.dp))
                UsageMeterRow(
                    label = "Voice Minutes",
                    valueText = voiceLabel,
                    progress = (study.effectiveVoiceSecondsToday / (DAILY_FREE_VOICE_MINUTES * 60f)).coerceIn(0f, 1f),
                    accent = AccentCyan
                )
                Spacer(Modifier.height(8.dp))
                UsageMeterRow(
                    label = "AI Script & Chat Exports",
                    valueText = "${study.effectiveExportsToday} / $DAILY_FREE_EXPORTS",
                    progress = (study.effectiveExportsToday / DAILY_FREE_EXPORTS.toFloat()).coerceIn(0f, 1f),
                    accent = AccentEmerald
                )
            }

            Spacer(Modifier.height(16.dp))

            INR_PRICING_PLANS.forEach { plan ->
                PlanCard(
                    plan = plan,
                    selected = plan.id == selectedPlanId,
                    onClick = { selectedPlanId = plan.id }
                )
                Spacer(Modifier.height(10.dp))
            }

            // UPI-Ready Framing (UI preview only)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .border(1.dp, AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "UPI-Ready Preview • GPay • PhonePe • Paytm • BHIM",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "UI preview only — no payment gateway or charge active yet.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    Toast.makeText(
                        context,
                        "${selectedPlan.title} (${selectedPlan.priceDisplay}${selectedPlan.cadenceLabel}) selected — UPI preview only, no charge made.",
                        Toast.LENGTH_LONG
                    ).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pricing_continue_upi_button")
            ) {
                Text(
                    if (selectedPlan.id == "free_tier") "Continue with Free Access (Daily Limits)"
                    else "Preview UPI • ${selectedPlan.priceDisplay}${selectedPlan.cadenceLabel}",
                    color = BgAmoled,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: PricingPlan,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        selected -> AccentCyan
        plan.isHighlighted -> AccentEmerald.copy(alpha = 0.55f)
        else -> CardBorder
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.id}")
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF0A1D24) else CardDark)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        plan.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (plan.badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (plan.isHighlighted) AccentCyan.copy(alpha = 0.2f)
                                    else AccentEmerald.copy(alpha = 0.2f)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                plan.badge,
                                color = if (plan.isHighlighted) AccentCyan else AccentEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Text(plan.perUnitNote, color = TextMuted, fontSize = 11.5.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    plan.priceDisplay,
                    color = if (selected) AccentCyan else TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(plan.cadenceLabel, color = TextMuted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        plan.features.forEach { feat ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (selected) AccentCyan else AccentEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(feat, color = TextPrimary.copy(alpha = 0.9f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun UsageMeterRow(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, color = TextMuted, fontSize = 11.5.sp)
            Text(valueText, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (progress >= 1f) Color(0xFFFF6B6B) else accent,
            trackColor = BgAmoled
        )
    }
}
