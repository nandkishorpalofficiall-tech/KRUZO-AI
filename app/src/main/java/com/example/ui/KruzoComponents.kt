package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KruzoConfig
import com.example.data.OrbType
import com.example.data.OverlayStyle
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KruzoOrb(
    orbType: OrbType,
    hue: Float,
    sizeScale: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean = false,
    audioLevel: Float = 0f,
    baseSize: Dp = 196.dp,
    showMic: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val active = isListening || isSpeaking || isThinking
    val inf = rememberInfiniteTransition(label = "kruzo_orb")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when {
                    isListening || isSpeaking -> 2200
                    isThinking -> 1400
                    else -> 7200
                },
                easing = LinearEasing
            )
        ),
        label = "orb_angle"
    )
    val basePulse by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = if (active) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (active) 620 else 1500, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val reactiveBoost = if (isListening || isSpeaking) audioLevel.coerceIn(0f, 1f) * 0.16f else 0f
    val pulse = basePulse + reactiveBoost

    val c1 = remember(hue) { Color.hsv(hue.coerceIn(0f, 360f), 0.92f, 1f) }
    val c2 = remember(hue) { Color.hsv((hue + 48f) % 360f, 0.85f, 1f) }
    val c3 = remember(hue) { Color.hsv((hue + 320f) % 360f, 0.78f, 1f) }
    val sz = baseSize * sizeScale.coerceIn(0.55f, 1.15f)
    val orbDesc = when {
        isListening -> "Listening. Tap to pause."
        isSpeaking -> "Speaking. Tap to stop."
        else -> stringResource(R.string.cd_talk)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sz)
            .semantics { contentDescription = orbDesc }
            .then(
                if (onClick != null) {
                    Modifier
                        .testTag("kruzo_orb_button")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        )
                } else Modifier
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = (size.minDimension / 2f) * 0.68f * pulse
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c1.copy(alpha = if (active) 0.56f else 0.36f),
                        c2.copy(alpha = if (active) 0.24f else 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r * 1.56f
                ),
                radius = r * 1.56f,
                center = center
            )

            when (orbType) {
                OrbType.CLASSIC -> {
                    for (i in 0 until 72) {
                        val theta = Math.toRadians(i * 13.0 + angle)
                        val phi = Math.toRadians(i * 25.0 + angle * 0.65)
                        val rr = r * (0.48f + 0.50f * ((i % 7) / 7f))
                        val dotColor = when (i % 3) {
                            0 -> c1
                            1 -> c2
                            else -> c3
                        }
                        drawCircle(
                            color = dotColor.copy(alpha = 0.85f),
                            radius = (2.4f + (i % 3)) * (if (active) 1.25f else 1f),
                            center = Offset(
                                center.x + (rr * cos(theta) * sin(phi)).toFloat(),
                                center.y + (rr * sin(theta)).toFloat()
                            )
                        )
                    }
                    rotate(angle, center) {
                        drawOval(
                            brush = Brush.sweepGradient(listOf(c1, c2, Color.White.copy(0.75f), c1)),
                            topLeft = Offset(center.x - r, center.y - r * 0.42f),
                            size = Size(r * 2f, r * 0.84f),
                            style = Stroke(width = 3.5f)
                        )
                    }
                    rotate(-angle * 0.7f, center) {
                        drawOval(
                            brush = Brush.sweepGradient(listOf(c2.copy(0.7f), c3.copy(0.7f), c2.copy(0.7f))),
                            topLeft = Offset(center.x - r * 0.88f, center.y - r * 0.36f),
                            size = Size(r * 1.76f, r * 0.72f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
                OrbType.ENERGY -> {
                    for (k in 1..4) {
                        rotate(angle * (if (k % 2 == 0) 1.05f else -1.25f) + k * 42f, center) {
                            drawOval(
                                color = (if (k % 2 == 0) c1 else c2).copy(alpha = 0.72f),
                                topLeft = Offset(center.x - r * 0.96f, center.y - r * (0.34f + k * 0.08f)),
                                size = Size(r * 1.92f, r * (0.68f + k * 0.16f)),
                                style = Stroke(width = 4f)
                            )
                        }
                    }
                }
                OrbType.NEON -> {
                    rotate(angle, center) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(c1, c2, Color.White, c3, c1)),
                            radius = r * 0.96f,
                            center = center,
                            style = Stroke(width = 9f)
                        )
                    }
                    drawCircle(
                        color = c1.copy(alpha = 0.22f),
                        radius = r * 0.80f,
                        center = center
                    )
                    drawCircle(
                        color = c2.copy(alpha = 0.45f),
                        radius = r * 0.65f,
                        center = center,
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            if (showMic) {
                drawCircle(
                    brush = Brush.linearGradient(listOf(c1, c2)),
                    radius = r * 0.44f,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = r * 0.44f,
                    center = center,
                    style = Stroke(width = 2f)
                )
            }
        }
        if (showMic) {
            Icon(
                imageVector = when {
                    isSpeaking -> Icons.Rounded.Stop
                    isListening -> Icons.Rounded.GraphicEq
                    isThinking -> Icons.Rounded.AutoAwesome
                    else -> Icons.Rounded.Mic
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun AuraBorderOverlay(
    enabled: Boolean,
    primary: Color,
    secondary: Color
) {
    if (!enabled) return
    val inf = rememberInfiniteTransition(label = "aura_border")
    val shift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "aura_shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 4.dp.toPx()
        val colors = listOf(
            primary.copy(alpha = 0.45f + 0.35f * shift),
            secondary.copy(alpha = 0.35f + 0.35f * (1f - shift)),
            Color.Transparent,
            primary.copy(alpha = 0.45f + 0.35f * (1f - shift))
        )
        drawRoundRect(
            brush = Brush.linearGradient(colors),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
fun PremiumFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent1: Color,
    accent2: Color,
    testTag: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent1.copy(alpha = 0.20f), accent2.copy(alpha = 0.06f), CardDark)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accent1.copy(alpha = 0.58f), accent2.copy(alpha = 0.20f))
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(accent1, accent2)))
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            if (!badge.isNullOrBlank()) {
                Text(
                    text = badge,
                    color = accent1,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent1.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}

@Composable
fun KruzoBottomBar(
    route: String,
    cfg: KruzoConfig,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    audioLevel: Float,
    onNav: (String) -> Unit,
    onOrb: () -> Unit
) {
    val p = cfg.palette
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color.Transparent, BgAmoled.copy(alpha = 0.94f), BgAmoled))
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(86.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .height(62.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(BgElevated.copy(alpha = 0.96f))
                .border(1.dp, CardBorder, RoundedCornerShape(26.dp))
        ) {
            NavItem(
                label = "Home",
                icon = if (route == "home") Icons.Rounded.Home else Icons.Outlined.Home,
                selected = route == "home",
                activeColor = p.primary,
                testTag = "nav_home"
            ) { onNav("home") }
            NavItem(
                label = "Chat",
                icon = if (route == "chat") Icons.Rounded.ChatBubble else Icons.Rounded.ChatBubbleOutline,
                selected = route == "chat",
                activeColor = p.primary,
                testTag = "nav_chat"
            ) { onNav("chat") }
            Spacer(Modifier.width(68.dp))
            NavItem(
                label = "Lens",
                icon = if (route == "lens") Icons.Rounded.PhotoCamera else Icons.Outlined.PhotoCamera,
                selected = route == "lens",
                activeColor = p.primary,
                testTag = "nav_lens"
            ) { onNav("lens") }
            NavItem(
                label = "Settings",
                icon = if (route == "settings") Icons.Rounded.Settings else Icons.Outlined.Settings,
                selected = route == "settings",
                activeColor = p.primary,
                testTag = "nav_settings"
            ) { onNav("settings") }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(66.dp)
                .testTag("bottom_companion_button")
                .clip(CircleShape)
                .background(BgAmoled)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(p.primary, p.secondary)),
                    shape = CircleShape
                )
                .clickable(onClick = onOrb)
        ) {
            CompanionAvatar(
                style = cfg.bottomBarStyle,
                cfg = cfg,
                size = 58.dp,
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                audioLevel = audioLevel,
                showNameAsMonogram = true
            )
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) activeColor else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(CardDark)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.16f))
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        }
        if (!badge.isNullOrBlank()) {
            Text(
                text = badge,
                color = accent,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted
        )
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color = MaterialTheme.colorScheme.primary,
    testTag: String,
    onChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardDark)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
fun CompanionAvatar(
    style: OverlayStyle,
    cfg: KruzoConfig,
    size: Dp,
    modifier: Modifier = Modifier,
    isListening: Boolean = false,
    isSpeaking: Boolean = false,
    isThinking: Boolean = false,
    audioLevel: Float = 0f,
    showNameAsMonogram: Boolean = false
) {
    val p = cfg.palette
    val displayName = cfg.displayOverlayName
    when (style) {
        OverlayStyle.PET -> {
            Image(
                painter = painterResource(R.drawable.img_kruzo_pet_1797793517370),
                contentDescription = stringResource(R.string.cd_kruzo_pet_logo),
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }
        OverlayStyle.ORB -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
            ) {
                KruzoOrb(
                    orbType = cfg.orbType,
                    hue = cfg.orbHue,
                    sizeScale = 0.92f,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    isThinking = isThinking,
                    audioLevel = audioLevel,
                    baseSize = size,
                    showMic = false
                )
            }
        }
        OverlayStyle.NAME -> {
            if (showNameAsMonogram) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(p.primary.copy(alpha = 0.35f), CardDark)))
                ) {
                    val text = if (displayName.length <= 4) displayName else displayName.take(2).uppercase()
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = if (text.length <= 2) (size.value * 0.34f).sp else (size.value * 0.22f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = modifier
                        .height(size)
                        .clip(CircleShape)
                        .background(CardDark)
                        .border(1.5.dp, p.primary, CircleShape)
                        .padding(horizontal = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(p.primary)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = displayName,
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CompanionStudioSection(
    cfg: KruzoConfig,
    onHomeStyle: (OverlayStyle) -> Unit,
    onBottomBarStyle: (OverlayStyle) -> Unit,
    onOverlayStyle: (OverlayStyle) -> Unit,
    onApplyAll: (OverlayStyle) -> Unit,
    onSaveOverlayName: (String) -> Unit,
    onToggleOverlay: ((Boolean) -> Unit)? = null
) {
    val p = cfg.palette
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var nameDraft by remember(cfg.overlayCustomName) { mutableStateOf(cfg.overlayCustomName) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Live Preview Strip
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardDark)
                .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                .padding(vertical = 16.dp, horizontal = 10.dp)
        ) {
            PreviewSlot("Home", cfg.homeCompanionStyle, cfg, showMonogram = true)
            PreviewSlot("Bottom", cfg.bottomBarStyle, cfg, showMonogram = true)
            PreviewSlot("Overlay", cfg.overlayStyle, cfg, showMonogram = false)
        }

        Spacer(Modifier.height(14.dp))

        // Custom Overlay Name Input
        Text(
            "Custom Overlay Name",
            color = TextMuted,
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CardDark)
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 16) nameDraft = it },
                placeholder = {
                    Text(
                        "Type name for overlay (${cfg.userName.ifBlank { "Kruzo" }})",
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onSaveOverlayName(nameDraft)
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = p.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("overlay_custom_name_input")
            )
            IconButton(
                onClick = {
                    onSaveOverlayName(nameDraft)
                    focusManager.clearFocus()
                    keyboard?.hide()
                },
                modifier = Modifier.testTag("overlay_custom_name_save_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Save overlay name", tint = p.primary)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Quick Apply-to-All Row
        Text("Apply Everywhere", color = TextMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OverlayStyle.entries.forEach { st ->
                val allMatch = cfg.homeCompanionStyle == st &&
                    cfg.bottomBarStyle == st &&
                    cfg.overlayStyle == st
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("companion_apply_all_${st.name.lowercase()}")
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (allMatch) p.primary else CardDark)
                        .border(1.dp, if (allMatch) p.primary else CardBorder, RoundedCornerShape(14.dp))
                        .clickable { onApplyAll(st) }
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        "All ${st.shortLabel}",
                        color = if (allMatch) Color.White else TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Individual Spot Pickers
        CompanionSpotPickerRow(
            title = "Home Screen Logo",
            selected = cfg.homeCompanionStyle,
            accent = p.primary,
            tagPrefix = "home_companion",
            onSelect = onHomeStyle
        )
        Spacer(Modifier.height(10.dp))
        CompanionSpotPickerRow(
            title = "Bottom Bar Button",
            selected = cfg.bottomBarStyle,
            accent = p.primary,
            tagPrefix = "bottom_companion",
            onSelect = onBottomBarStyle
        )
        Spacer(Modifier.height(10.dp))
        CompanionSpotPickerRow(
            title = "Floating Screen Overlay",
            selected = cfg.overlayStyle,
            accent = p.primary,
            tagPrefix = "overlay_style",
            onSelect = onOverlayStyle
        )

        if (onToggleOverlay != null) {
            Spacer(Modifier.height(14.dp))
            ToggleRow(
                title = "Floating Companion Overlay",
                subtitle = "Show ${cfg.overlayStyle.label} (${cfg.displayOverlayName}) over other apps",
                checked = cfg.overlayEnabled,
                accent = p.primary,
                testTag = "aura_overlay_toggle",
                onChange = onToggleOverlay
            )
        }
    }
}

@Composable
private fun PreviewSlot(
    label: String,
    style: OverlayStyle,
    cfg: KruzoConfig,
    showMonogram: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(48.dp)
        ) {
            CompanionAvatar(
                style = style,
                cfg = cfg,
                size = if (!showMonogram && style == OverlayStyle.NAME) 38.dp else 44.dp,
                showNameAsMonogram = showMonogram
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = TextMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CompanionSpotPickerRow(
    title: String,
    selected: OverlayStyle,
    accent: Color,
    tagPrefix: String,
    onSelect: (OverlayStyle) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardDark)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OverlayStyle.entries.forEach { st ->
                val active = selected == st
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_${st.name.lowercase()}")
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accent.copy(alpha = 0.24f) else BgAmoled.copy(alpha = 0.55f))
                        .border(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) accent else CardBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(st) }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        st.shortLabel,
                        color = if (active) TextPrimary else TextMuted,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
