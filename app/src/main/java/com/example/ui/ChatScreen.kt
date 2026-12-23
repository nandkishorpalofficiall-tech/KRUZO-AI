package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.KruzoConfig
import com.example.data.KruzoPersona
import com.example.data.LIVE_SESSION_FALLBACK_REPLY
import com.example.data.StudyLanguage
import com.example.data.buildChatExportMarkdown
import com.example.data.localizedCopy
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private val starterPrompts = listOf(
    "Summarize the top 3 productivity habits",
    "What time is it right now?",
    "Save note Buy milk and coffee",
    "Give me a quick 2-minute workout"
)

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    cfg: KruzoConfig,
    offline: Boolean,
    isThinking: Boolean,
    streamingReply: String,
    vaultLocked: Boolean,
    onRequestUnlock: () -> Unit,
    onLockVault: () -> Unit,
    onPickPersona: (KruzoPersona) -> Unit,
    onSend: (String) -> Unit,
    onSendPhoto: (Bitmap, String) -> Unit,
    onOpenPrompts: () -> Unit,
    onMic: () -> Unit,
    onSpeak: (String) -> Unit,
    onRegenerate: () -> Unit,
    onTogglePin: (String) -> Unit,
    onClear: () -> Unit,
    onEdit: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onAnswerShared: () -> Unit = {},
    onStartLiveSession: () -> Unit = onMic,
    isVoiceMuted: Boolean = false,
    onToggleMute: () -> Unit = {},
    studyLanguage: StudyLanguage = StudyLanguage.HINGLISH,
    onRecordExport: () -> Unit = {}
) {
    val copy = remember(studyLanguage) { localizedCopy(studyLanguage) }
    if (vaultLocked) {
        BiometricLockGate(
            title = "Chat Memory Locked",
            subtitle = "Verify your identity to view and export saved conversations.",
            accent = cfg.palette.primary,
            onUnlockClick = onRequestUnlock
        )
        return
    }

    var txt by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showPinnedOnly by remember { mutableStateOf(false) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val p = cfg.palette
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val imeOpen = WindowInsets.ime.getBottom(density) > 0

    val pinnedCount = remember(messages) { messages.count { it.isPinned } }
    val displayedMessages = remember(messages, searchQuery, showPinnedOnly) {
        messages.filter { msg ->
            (!showPinnedOnly || msg.isPinned) &&
                (searchQuery.isBlank() || msg.text.contains(searchQuery, ignoreCase = true))
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (maxDim / sampleSize > 1280) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }.onSuccess { bmp ->
                if (bmp != null) {
                    attachedBitmap = bmp
                } else {
                    Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(context, "Unable to open selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val md = buildChatExportMarkdown(messages, cfg)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onRecordExport()
                Toast.makeText(context, "Conversation exported", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareChat() {
        val md = buildChatExportMarkdown(messages, cfg)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Kruzo AI Conversation")
            putExtra(Intent.EXTRA_TEXT, md)
        }
        runCatching {
            onAnswerShared()
            onRecordExport()
            context.startActivity(Intent.createChooser(sendIntent, "Share conversation"))
        }
    }

    LaunchedEffect(displayedMessages.size, streamingReply.isNotEmpty(), imeOpen) {
        val total = displayedMessages.size + if (streamingReply.isNotEmpty()) 1 else 0
        if (total > 0 && !showSearch) {
            listState.animateScrollToItem(total - 1)
        }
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, p.primary.copy(alpha = 0.6f), CircleShape)
                ) {
                    CompanionAvatar(
                        style = cfg.homeCompanionStyle,
                        cfg = cfg,
                        size = 38.dp,
                        showNameAsMonogram = true
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "KRUZO AI",
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (offline) "Offline Brain Active • Day-to-day ready"
                        else "${cfg.provider.shortName} • ${cfg.persona.shortLabel}${if (cfg.streamingEnabled) " • Live" else ""}",
                        color = if (offline) StatusGreen else p.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (cfg.biometricLockEnabled) {
                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("chat_lock_vault_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Lock vault", tint = p.primary)
                    }
                }
                IconButton(
                    onClick = onOpenPrompts,
                    modifier = Modifier.testTag("chat_prompts_button")
                ) {
                    Icon(Icons.Rounded.Style, contentDescription = "Prompt Library", tint = p.secondary)
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) searchQuery = ""
                        },
                        modifier = Modifier.testTag("chat_search_toggle_button")
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search messages",
                            tint = if (showSearch) p.primary else TextMuted
                        )
                    }
                    IconButton(
                        onClick = { shareChat() },
                        modifier = Modifier.testTag("chat_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.cd_share_chat), tint = TextMuted)
                    }
                    IconButton(
                        onClick = { saveMarkdownLauncher.launch("kruzo-chat.md") },
                        modifier = Modifier.testTag("chat_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, stringResource(R.string.cd_export_chat), tint = TextMuted)
                    }
                    IconButton(
                        onClick = {
                            onClear()
                            Toast.makeText(context, "Chat cleared", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("chat_clear_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = TextMuted
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showSearch) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardDark)
                        .border(1.dp, p.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search chat history...", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_search_input")
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Persona Quick Switcher + Voice Mute Toggle + Pinned Filter
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = !isVoiceMuted,
                    onClick = onToggleMute,
                    label = {
                        Text(
                            if (isVoiceMuted) "Muted" else "Voice On",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isVoiceMuted) Icons.AutoMirrored.Rounded.VolumeOff
                            else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isVoiceMuted) "Unmute voice" else "Mute voice",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("chat_mute_button")
                )
                if (pinnedCount > 0 || showPinnedOnly) {
                    FilterChip(
                        selected = showPinnedOnly,
                        onClick = { showPinnedOnly = !showPinnedOnly },
                        label = { Text("Pinned ($pinnedCount)", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    )
                }
                KruzoPersona.entries.forEach { persona ->
                    FilterChip(
                        selected = cfg.persona == persona,
                        onClick = { onPickPersona(persona) },
                        label = { Text(persona.shortLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isThinking && streamingReply.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = p.primary,
                    trackColor = CardDark
                )
            }

            Spacer(Modifier.height(8.dp))

            if (displayedMessages.isEmpty() && streamingReply.isEmpty()) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(p.primary.copy(alpha = 0.14f))
                            .border(1.dp, p.primary.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (searchQuery.isNotBlank() || showPinnedOnly) "No matching messages" else copy.chatEmptyTitle,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (searchQuery.isNotBlank() || showPinnedOnly) "Try clearing your filter or search query."
                        else copy.chatEmptySubtitle,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (searchQuery.isBlank() && !showPinnedOnly) {
                        Spacer(Modifier.height(18.dp))
                        copy.starterPrompts.forEach { sample ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CardDark)
                                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                                    .clickable { onSend(sample) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(sample, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(displayedMessages, key = { _, item -> item.id }) { idx, m ->
                        val isLastAi = !m.isUser && idx == displayedMessages.lastIndex && searchQuery.isBlank() && !showPinnedOnly
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (m.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (m.isUser) 18.dp else 4.dp,
                                            bottomEnd = if (m.isUser) 4.dp else 18.dp
                                        )
                                    )
                                    .background(if (m.isUser) p.primary.copy(alpha = 0.22f) else CardDark)
                                    .border(
                                        1.dp,
                                        if (m.isUser) p.primary.copy(alpha = 0.55f) else CardBorder,
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (m.isUser) 18.dp else 4.dp,
                                            bottomEnd = if (m.isUser) 4.dp else 18.dp
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                if (editingId == m.id) {
                                    TextField(
                                        value = editText,
                                        onValueChange = { editText = it },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (editText.isNotBlank()) onEdit(m.id, editText.trim())
                                                editingId = null
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                            }
                                        ),
                                        colors = TextFieldDefaults.colors(
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedIndicatorColor = p.primary,
                                            unfocusedIndicatorColor = CardBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        IconButton(onClick = {
                                            if (editText.isNotBlank()) onEdit(m.id, editText.trim())
                                            editingId = null
                                        }) {
                                            Icon(Icons.Rounded.Check, stringResource(R.string.cd_save), tint = p.primary)
                                        }
                                        IconButton(onClick = { editingId = null }) {
                                            Icon(Icons.Rounded.Close, stringResource(R.string.cd_cancel), tint = TextMuted)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = m.text,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${m.tag} • ${m.time}",
                                        color = TextMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!m.isUser) {
                                            IconButton(onClick = { onSpeak(m.text) }) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = stringResource(R.string.cd_speak),
                                                    tint = p.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (m.text == LIVE_SESSION_FALLBACK_REPLY) {
                                                Spacer(Modifier.width(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("start_live_session_chip")
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(p.primary.copy(alpha = 0.18f))
                                                        .border(1.dp, p.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                                        .clickable { onStartLiveSession() }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Mic,
                                                        contentDescription = null,
                                                        tint = p.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        "Start Live Session",
                                                        color = TextPrimary,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                        if (isLastAi) {
                                            IconButton(onClick = onRegenerate) {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    contentDescription = stringResource(R.string.cd_regenerate),
                                                    tint = p.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onTogglePin(m.id) }) {
                                            Icon(
                                                imageVector = if (m.isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = if (m.isPinned) "Unpin message" else "Pin message",
                                                tint = if (m.isPinned) p.primary else TextMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(m.text))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = stringResource(R.string.cd_copy),
                                                tint = TextMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            editText = m.text
                                            editingId = m.id
                                        }) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.cd_edit),
                                                tint = TextMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDelete(m.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.cd_delete),
                                                tint = TextMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live streaming reply bubble
                    if (streamingReply.isNotEmpty()) {
                        item(key = "streaming_bubble") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 310.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = 4.dp,
                                                bottomEnd = 18.dp
                                            )
                                        )
                                        .background(CardDark)
                                        .border(
                                            1.dp,
                                            p.primary.copy(alpha = 0.55f),
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = 4.dp,
                                                bottomEnd = 18.dp
                                            )
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "$streamingReply ▍",
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "STREAMING • ${cfg.provider.shortName.uppercase()}",
                                        color = p.secondary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Attached photo preview strip
            attachedBitmap?.let { bmp ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardDark)
                        .border(1.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(8.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Photo attached • Type a question & tap Send",
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { attachedBitmap = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Input bar sits flush above keyboard when IME is open, above bottom bar otherwise
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!imeOpen) Modifier.navigationBarsPadding() else Modifier)
                    .padding(top = 8.dp, bottom = if (imeOpen) 8.dp else 94.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                    .padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_photo_button")
                ) {
                    Icon(
                        Icons.Rounded.Image,
                        contentDescription = "Attach photo doubt",
                        tint = if (attachedBitmap != null) p.primary else TextMuted
                    )
                }
                IconButton(
                    onClick = onMic,
                    modifier = Modifier.testTag("chat_mic_button")
                ) {
                    Icon(
                        Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_talk),
                        tint = p.primary
                    )
                }
                val submitDraft: () -> Unit = {
                    val bmp = attachedBitmap
                    if (bmp != null) {
                        onSendPhoto(bmp, txt)
                        attachedBitmap = null
                        txt = ""
                    } else if (txt.isNotBlank()) {
                        onSend(txt)
                        txt = ""
                    }
                }
                TextField(
                    value = txt,
                    onValueChange = { txt = it },
                    placeholder = {
                        Text(
                            if (attachedBitmap != null) "Ask about this doubt in ${studyLanguage.label}..."
                            else copy.chatPlaceholder,
                            color = TextMuted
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
                        onSend = { submitDraft() }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter)
                            ) {
                                if (event.isShiftPressed) {
                                    // Shift+Enter inserts a newline naturally
                                    false
                                } else {
                                    submitDraft()
                                    true
                                }
                            } else {
                                false
                            }
                        }
                        .testTag("chat_input"),
                    maxLines = 4
                )
                IconButton(
                    onClick = submitDraft,
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = p.primary
                    )
                }
            }
        }
    }
}
