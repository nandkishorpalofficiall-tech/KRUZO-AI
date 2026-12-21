package com.example.ui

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KruzoConfig
import com.example.data.PromptCategory
import com.example.data.PromptTemplate
import com.example.data.resolvePromptTemplate
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun PromptLibraryScreen(
    templates: List<PromptTemplate>,
    cfg: KruzoConfig,
    onRunPrompt: (String) -> Unit,
    onSaveTemplate: (String, PromptCategory, String, String?) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    var selectedFilter by remember { mutableStateOf("ALL") }
    var editingTemplate by remember { mutableStateOf<PromptTemplate?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var runTarget by remember { mutableStateOf<PromptTemplate?>(null) }

    val filtered = remember(templates, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> templates
            "FAV" -> templates.filter { it.isFavorite }
            else -> templates.filter { it.category.name == selectedFilter }
        }.sortedByDescending { it.isFavorite }
    }

    Scaffold(
        containerColor = BgAmoled,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTemplate = null
                    showCreateDialog = true
                },
                containerColor = p.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("prompts_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create prompt template")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("prompts_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Prompt Library", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "One-tap workflows & custom AI shortcuts",
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedFilter == "ALL",
                        onClick = { selectedFilter = "ALL" },
                        label = { Text("All") }
                    )
                    FilterChip(
                        selected = selectedFilter == "FAV",
                        onClick = { selectedFilter = "FAV" },
                        label = { Text("Favorites") }
                    )
                    PromptCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedFilter == cat.name,
                            onClick = { selectedFilter = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { tpl ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CardDark)
                                .border(1.dp, if (tpl.isFavorite) p.primary.copy(alpha = 0.45f) else CardBorder, RoundedCornerShape(18.dp))
                                .clickable {
                                    if ("{topic}" in tpl.body) runTarget = tpl
                                    else onRunPrompt(resolvePromptTemplate(tpl.body, "", cfg.userName))
                                }
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    tpl.category.label.uppercase(),
                                    color = AccentCyan,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AccentCyan.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { onToggleFavorite(tpl.id, tpl.isBuiltIn) },
                                    modifier = Modifier.testTag("prompt_fav_${tpl.id}")
                                ) {
                                    Icon(
                                        imageVector = if (tpl.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Toggle favorite",
                                        tint = if (tpl.isFavorite) p.primary else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (!tpl.isBuiltIn) {
                                    IconButton(onClick = {
                                        editingTemplate = tpl
                                        showCreateDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, stringResource(R.string.cd_edit), tint = TextMuted, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = TextMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(tpl.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tpl.body,
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = p.secondary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Run in Chat", color = p.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(84.dp)) }
                }
            }
        }
    }

    runTarget?.let { tpl ->
        var topic by remember(tpl.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { runTarget = null },
            containerColor = CardDark,
            title = { Text(tpl.title, color = TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Enter the text or topic to insert into this template:", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Paste text, code, or goal...") },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_topic_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalPrompt = resolvePromptTemplate(tpl.body, topic, cfg.userName)
                        runTarget = null
                        onRunPrompt(finalPrompt)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                    modifier = Modifier.testTag("prompt_run_confirm_button")
                ) {
                    Text("Run Prompt", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { runTarget = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    if (showCreateDialog) {
        var title by remember(editingTemplate?.id) { mutableStateOf(editingTemplate?.title.orEmpty()) }
        var body by remember(editingTemplate?.id) { mutableStateOf(editingTemplate?.body.orEmpty()) }
        var category by remember(editingTemplate?.id) { mutableStateOf(editingTemplate?.category ?: PromptCategory.CUSTOM) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = CardDark,
            title = { Text(if (editingTemplate == null) "New Prompt Template" else "Edit Template", color = TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Template Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Category", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp)
                    ) {
                        PromptCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Prompt Body (use {topic} or {name})") },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveTemplate(title, category, body, editingTemplate?.id)
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary)
                ) {
                    Text("Save Template", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
