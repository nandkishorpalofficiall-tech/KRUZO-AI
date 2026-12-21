package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.KruzoConfig
import com.example.data.StudyBadge
import com.example.data.StudyState
import com.example.data.generateReferralCode
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.io.File
import java.io.FileOutputStream

@Composable
fun BadgesAndShareScreen(
    cfg: KruzoConfig,
    study: StudyState,
    onClaimStreakReward: (Int) -> Unit,
    onAnswerShared: () -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    val referralCode = study.referralCode.ifBlank { generateReferralCode(cfg.userName) }
    val inviteLink = "https://aajkaplan.in/join?ref=$referralCode"

    var selectedBadge by remember {
        mutableStateOf(
            StudyBadge.entries.firstOrNull { it.id in study.unlockedBadgeIds } ?: StudyBadge.PEHLA_KADAM
        )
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("badges_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text("Badges & Share Card", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Progress-only rewards • No hours-spent pressure",
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Square WhatsApp Share Card Preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(p.cardTint, Color(0xFF0E1428), Color(0xFF07070F))
                        )
                    )
                    .border(2.dp, p.primary.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        "AAJ KA PLAN • ${study.examTrack.label}",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            selectedBadge.title,
                            color = TextPrimary,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            cfg.userName,
                            color = AccentCyan,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${study.streakDays} din streak • ${study.freeMockTestsEarned} free mock tests earned",
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Join with $referralCode — dono ko 1 free mock test!",
                            color = StatusGreen,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(inviteLink, color = TextMuted, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    val shared = shareSquareBadgeCard(
                        context = context,
                        userName = cfg.userName,
                        badge = selectedBadge,
                        trackLabel = study.examTrack.label,
                        streakDays = study.streakDays,
                        inviteLink = inviteLink,
                        primaryColor = p.primary.toArgb(),
                        secondaryColor = p.secondary.toArgb()
                    )
                    if (shared) {
                        onAnswerShared()
                    } else {
                        Toast.makeText(context, "Could not generate share card", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("badges_whatsapp_share_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_share_whatsapp), tint = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text(
                    "One-Tap WhatsApp Share Card",
                    color = Color.Black,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(Modifier.height(20.dp))

            // Streak Milestone Rewards (7, 30, 100 days)
            Text("Streak Rewards", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(7 to "1 Mock", 30 to "3 Mocks", 100 to "10 Mocks").forEach { (days, reward) ->
                    val reached = study.streakDays >= days || study.longestStreak >= days
                    val claimed = days in study.streakRewardsClaimed
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (claimed) StatusGreen.copy(alpha = 0.14f) else CardDark)
                            .border(
                                1.dp,
                                when {
                                    claimed -> StatusGreen
                                    reached -> p.primary
                                    else -> CardBorder
                                },
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = reached && !claimed) {
                                onClaimStreakReward(days)
                                Toast.makeText(context, "Unlocked $reward! 🎉", Toast.LENGTH_SHORT).show()
                            }
                            .padding(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (reached) Color(0xFFFF9800) else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Text("$days din", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            if (claimed) "Claimed ✅" else if (reached) "Tap Claim" else reward,
                            color = if (claimed) StatusGreen else TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // All 6 Progress Badges
            Text("Learning Badges (tap to preview on card)", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            StudyBadge.entries.forEach { badge ->
                val unlocked = badge.id in study.unlockedBadgeIds
                val (cur, goal) = study.badgeProgress(badge)
                val selected = selectedBadge == badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) p.cardTint else CardDark)
                        .border(1.dp, if (selected) p.primary else if (unlocked) StatusGreen.copy(0.45f) else CardBorder, RoundedCornerShape(18.dp))
                        .clickable { selectedBadge = badge }
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) p.primary.copy(alpha = 0.22f) else BgAmoled)
                    ) {
                        Icon(
                            imageVector = when {
                                unlocked -> Icons.Rounded.EmojiEvents
                                badge.isSurprise -> Icons.Rounded.AutoAwesome
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (unlocked) p.primary else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(badge.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            if (badge.isSurprise && !unlocked) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "SURPRISE",
                                    color = AccentEmerald,
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AccentEmerald.copy(alpha = 0.14f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(badge.subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (cur.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (unlocked) StatusGreen else p.primary,
                            trackColor = BgAmoled
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (unlocked) "DONE" else "$cur/$goal",
                        color = if (unlocked) StatusGreen else TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun shareSquareBadgeCard(
    context: Context,
    userName: String,
    badge: StudyBadge,
    trackLabel: String,
    streakDays: Int,
    inviteLink: String,
    primaryColor: Int,
    secondaryColor: Int
): Boolean = runCatching {
    val size = 1080
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Background card
    paint.color = android.graphics.Color.parseColor("#0A0C1A")
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    // Border frame
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 14f
    paint.color = primaryColor
    canvas.drawRoundRect(RectF(36f, 36f, size - 36f, size - 36f), 64f, 64f, paint)
    paint.style = Paint.Style.FILL

    // Badge circle
    paint.color = primaryColor
    canvas.drawCircle(size / 2f, 410f, 128f, paint)
    paint.color = android.graphics.Color.WHITE
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 96f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("★", size / 2f, 444f, paint)

    // Top tag
    paint.color = secondaryColor
    paint.textSize = 42f
    canvas.drawText("AAJ KA PLAN • $trackLabel", size / 2f, 170f, paint)

    // Badge Title
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 74f
    canvas.drawText(badge.title, size / 2f, 640f, paint)

    // Student Name
    paint.color = android.graphics.Color.parseColor("#38BDF8")
    paint.textSize = 54f
    canvas.drawText(userName, size / 2f, 725f, paint)

    // Streak
    paint.color = android.graphics.Color.parseColor("#CBD5E1")
    paint.textSize = 40f
    paint.typeface = Typeface.DEFAULT
    canvas.drawText("$streakDays din streak • Real learning progress", size / 2f, 805f, paint)

    // Invite CTA
    paint.color = android.graphics.Color.parseColor("#22C55E")
    paint.textSize = 38f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("Join karo — dono ko 1 FREE Mock Test!", size / 2f, 925f, paint)

    paint.color = android.graphics.Color.parseColor("#94A3B8")
    paint.textSize = 30f
    paint.typeface = Typeface.DEFAULT
    canvas.drawText(inviteLink, size / 2f, 985f, paint)

    val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
    val outFile = File(dir, "aaj_ka_plan_badge.png")
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bmp.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "Maine Aaj ka Plan par '${badge.title}' badge unlock kiya! Join karo — dono ko 1 free mock test milega: $inviteLink"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share via WhatsApp"))
    true
}.getOrDefault(false)
