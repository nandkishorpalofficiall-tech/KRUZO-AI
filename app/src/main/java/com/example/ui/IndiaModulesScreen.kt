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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.COMMON_INDIAN_FOODS
import com.example.data.IndianFoodItem
import com.example.data.ProteinLogEntry
import com.example.data.ReelScriptStyle
import com.example.data.StudyState
import com.example.data.VIVA_QUESTION_BANK
import com.example.data.VivaPrepMode
import com.example.data.buildExamSolverPrompt
import com.example.data.generateInstantReelScript
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun ModuleTopBar(
    title: String,
    subtitle: String,
    accent: Color,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("module_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
        }
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = accent, style = MaterialTheme.typography.labelSmall)
        }
    }
}

// ============================================================
// 1. EXAM & VIVA PREP (Diploma / Engineering / Placements Viva Mode)
// ============================================================

@Composable
fun ExamVivaPrepScreen(
    study: StudyState,
    billingEnabled: Boolean = false,
    onSolveInChat: (String) -> Unit,
    onOpenUpgrade: () -> Unit,
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(VivaPrepMode.DIPLOMA) }
    var subject by remember { mutableStateOf("Electrical / Circuits") }
    var topic by remember { mutableStateOf("") }
    var marks by remember { mutableIntStateOf(5) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var showAnswer by remember { mutableStateOf(false) }

    val deck = remember(mode) { VIVA_QUESTION_BANK.filter { it.mode == mode } }
    val currentCard = deck[cardIndex % deck.size]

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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ModuleTopBar(
                title = "Exam & Viva Prep",
                subtitle = "Syllabus solver • Marks breakdown • Lab & HR viva",
                accent = AccentCyan,
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            // Mode switcher: Diploma | Engineering | Placements
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                VivaPrepMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = {
                            mode = m
                            cardIndex = 0
                            showAnswer = false
                            val first = VIVA_QUESTION_BANK.firstOrNull { it.mode == m }
                            if (first != null) subject = first.subject
                        },
                        label = { Text("${m.label} (${m.badge})", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                            selectedLabelColor = AccentCyan
                        ),
                        modifier = Modifier.testTag("viva_mode_${m.name}")
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Syllabus Solver Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardDark)
                    .border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Syllabus Marks Breakdown Solver", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject / Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("viva_subject_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Question or topic (e.g. Kirchhoff's Law, Rifle drill)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("viva_topic_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Marks:", color = TextMuted, fontSize = 12.sp)
                    listOf(2, 5, 10).forEach { m ->
                        FilterChip(
                            selected = marks == m,
                            onClick = { marks = m },
                            label = { Text("${m}M") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = AccentEmerald
                            )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val finalTopic = topic.trim().ifBlank { currentCard.question }
                        val prompt = buildExamSolverPrompt(mode, subject.ifBlank { mode.label }, finalTopic, marks, study.language)
                        onSolveInChat(prompt)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("viva_solve_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BgAmoled, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Solve for ${marks} Marks in ${study.language.label}", color = BgAmoled, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Rapid-Fire Viva Flashcard Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
                    .testTag("viva_flashcard")
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "RAPID-FIRE ${mode.label.uppercase(Locale.US)} VIVA",
                        color = AccentEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        "${(cardIndex % deck.size) + 1} / ${deck.size}",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(currentCard.subject, color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(currentCard.question, color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))

                if (showAnswer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BgAmoled)
                            .border(1.dp, AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(currentCard.shortAnswer, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Tip: ${currentCard.markTip}", color = AccentEmerald, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showAnswer = !showAnswer },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("viva_toggle_answer_button")
                    ) {
                        Icon(
                            if (showAnswer) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showAnswer) "Hide" else "Show Answer")
                    }
                    Button(
                        onClick = {
                            cardIndex = (cardIndex + 1) % deck.size
                            showAnswer = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("viva_next_question_button")
                    ) {
                        Text("Next Q", color = BgAmoled, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (billingEnabled) {
                OutlinedButton(
                    onClick = onOpenUpgrade,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Free tier included • Full access ₹5/day or ₹30/week", color = AccentCyan, fontSize = 12.5.sp)
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viva_free_beta_badge")
                        .clip(RoundedCornerShape(14.dp))
                        .background(AccentEmerald.copy(alpha = 0.14f))
                        .border(1.dp, AccentEmerald.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        "Free Beta — All Features Unlocked",
                        color = AccentEmerald,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

// ============================================================
// 2. INDIAN DIET & PROTEIN TRACKER (100g+ & Mess Budget)
// ============================================================

@Composable
fun ProteinTrackerScreen(
    study: StudyState,
    onAddLog: (ProteinLogEntry) -> Unit,
    onDeleteLog: (String) -> Unit,
    onUpdateTarget: (Int) -> Unit,
    onUpdateBudget: (Int) -> Unit,
    onAskCoach: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showMessOnly by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customProtein by remember { mutableStateOf("") }
    var customCost by remember { mutableStateOf("") }

    val proteinProgress = (study.todayProteinGrams / study.proteinTargetGrams.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val budgetProgress = (study.todayProteinCostInr / study.dailyMessBudgetInr.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val foods = remember(showMessOnly) {
        if (showMessOnly) COMMON_INDIAN_FOODS.filter { it.isMessFriendly } else COMMON_INDIAN_FOODS
    }
    val remainingGrams = (study.proteinTargetGrams - study.todayProteinGrams).coerceAtLeast(0)
    val remainingBudget = study.dailyMessBudgetInr - study.todayProteinCostInr

    fun quickAdd(item: IndianFoodItem) {
        val now = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        onAddLog(
            ProteinLogEntry(
                foodName = item.name,
                servingLabel = item.servingLabel,
                proteinGrams = item.proteinGrams,
                costInr = item.approxCostInr,
                timeLabel = now
            )
        )
        Toast.makeText(context, "+${item.proteinGrams}g ${item.name}", Toast.LENGTH_SHORT).show()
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ModuleTopBar(
                title = "Indian Protein Tracker",
                subtitle = "100g+ target • Dal, paneer, eggs, soy, whey • Mess budget",
                accent = AccentEmerald,
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            // Daily Target & Mess Budget Summary Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardDark)
                    .border(
                        1.dp,
                        if (study.todayProteinGrams >= study.proteinTargetGrams) AccentEmerald else AccentCyan.copy(alpha = 0.4f),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp)
                    .testTag("protein_summary_card")
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("TODAY'S PROTEIN", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${study.todayProteinGrams}g / ${study.proteinTargetGrams}g",
                            color = if (study.todayProteinGrams >= study.proteinTargetGrams) AccentEmerald else TextPrimary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("protein_total_text")
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("MESS / TIFFIN BUDGET", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "₹${study.todayProteinCostInr} / ₹${study.dailyMessBudgetInr}",
                            color = if (remainingBudget < 0) Color(0xFFFF6B6B) else AccentCyan,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { proteinProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = AccentEmerald,
                    trackColor = BgAmoled
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { budgetProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (remainingBudget < 0) Color(0xFFFF6B6B) else AccentCyan,
                    trackColor = BgAmoled
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(80, 100, 120, 150).forEach { target ->
                        FilterChip(
                            selected = study.proteinTargetGrams == target,
                            onClick = { onUpdateTarget(target) },
                            label = { Text("${target}g") }
                        )
                    }
                    listOf(100, 150, 250).forEach { b ->
                        FilterChip(
                            selected = study.dailyMessBudgetInr == b,
                            onClick = { onUpdateBudget(b) },
                            label = { Text("₹$b/d") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAskCoach(
                            "I need ${remainingGrams}g more Indian protein today within ₹${remainingBudget.coerceAtLeast(20)} (mess/tiffin friendly like dal, soy chunks, paneer, eggs, curd, roti). Suggest the cheapest high-protein combo."
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("protein_ask_coach_button")
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = BgAmoled, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (remainingGrams == 0) "Goal hit! Ask recovery tip" else "Plan remaining ${remainingGrams}g in Chat",
                        color = BgAmoled,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Quick-Add Indian Foods
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Quick-Add Indian Foods", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = showMessOnly,
                    onClick = { showMessOnly = !showMessOnly },
                    label = { Text("Mess Friendly", fontSize = 11.5.sp) }
                )
            }
            Spacer(Modifier.height(8.dp))

            foods.chunked(2).forEach { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    pair.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_add_${item.id}")
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                                .clickable { quickAdd(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${item.servingLabel} • ₹${item.approxCostInr}", color = TextMuted, fontSize = 11.sp, maxLines = 1)
                            }
                            Text("+${item.proteinGrams}g", color = AccentEmerald, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Custom Food Entry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Text("Add custom tiffin / meal", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Food name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customProtein,
                        onValueChange = { customProtein = it.filter(Char::isDigit) },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customCost,
                        onValueChange = { customCost = it.filter(Char::isDigit) },
                        label = { Text("Cost (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val grams = customProtein.toIntOrNull() ?: 0
                            if (grams > 0) {
                                val now = SimpleDateFormat("h:mm a", Locale.US).format(Date())
                                onAddLog(
                                    ProteinLogEntry(
                                        foodName = customName.trim().ifBlank { "Custom Meal" },
                                        servingLabel = "1 serving",
                                        proteinGrams = grams,
                                        costInr = customCost.toIntOrNull() ?: 0,
                                        timeLabel = now
                                    )
                                )
                                customName = ""
                                customProtein = ""
                                customCost = ""
                            }
                        },
                        modifier = Modifier.testTag("protein_custom_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add custom food", tint = AccentEmerald)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Today's Logs
            Text("Logged Today (${study.todayProteinLogs.size})", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (study.todayProteinLogs.isEmpty()) {
                Text("Tap any Indian food above to start logging toward ${study.proteinTargetGrams}g.", color = TextMuted, fontSize = 12.5.sp)
            } else {
                study.todayProteinLogs.forEach { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardDark)
                            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.foodName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${entry.servingLabel} • ₹${entry.costInr} ${if (entry.timeLabel.isNotBlank()) "• ${entry.timeLabel}" else ""}", color = TextMuted, fontSize = 11.sp)
                        }
                        Text("${entry.proteinGrams}g", color = AccentEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        IconButton(onClick = { onDeleteLog(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove entry", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

// ============================================================
// 3. 9:16 REEL SCRIPT ENGINE
// ============================================================

@Composable
fun ReelScriptScreen(
    study: StudyState,
    onPolishInChat: (String) -> Unit,
    onRecordExport: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var style by remember { mutableStateOf(ReelScriptStyle.STORYBOOK) }
    var topic by remember { mutableStateOf("") }

    val script = remember(style, topic, study.language) {
        generateInstantReelScript(style, topic, study.language)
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ModuleTopBar(
                title = "9:16 Reel Script Engine",
                subtitle = "Scroll-stopping hooks • Scene beats • Captions",
                accent = AccentCyan,
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                ReelScriptStyle.entries.forEach { s ->
                    FilterChip(
                        selected = style == s,
                        onClick = { style = s },
                        label = { Text(s.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                            selectedLabelColor = AccentCyan
                        ),
                        modifier = Modifier.testTag("reel_style_${s.name}")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Reel topic or story idea") },
                placeholder = { Text("e.g. Hostel chai vs discipline, Indian moral story...") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("reel_topic_input")
            )

            Spacer(Modifier.height(14.dp))

            // 9:16 Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardDark)
                    .border(1.5.dp, AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
                    .testTag("reel_script_preview")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "9:16 • ${style.tag.uppercase(Locale.US)} • ${study.language.label.uppercase(Locale.US)}",
                        color = AccentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("HOOK (0–3s)", color = AccentEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(script.hook, color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))

                script.scenes.forEach { (time, line) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgAmoled)
                            .padding(10.dp)
                    ) {
                        Text(
                            time,
                            color = AccentCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.width(54.dp)
                        )
                        Text(line, color = TextPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("CAPTION", color = TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(script.caption, color = TextPrimary, fontSize = 12.5.sp)
                Spacer(Modifier.height(4.dp))
                Text(script.hashtags, color = AccentEmerald, fontSize = 11.5.sp)
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(script.asExportText()))
                        onRecordExport()
                        Toast.makeText(context, "9:16 script copied!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reel_copy_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, script.asExportText())
                        }
                        onRecordExport()
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share 9:16 script")) }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reel_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = {
                    val chosenTopic = topic.trim().ifBlank { "${style.label} Indian story" }
                    onPolishInChat(
                        "Write a full viral 30-second 9:16 Instagram Reel script in ${study.language.label} " +
                            "in ${style.label} style about: \"$chosenTopic\". Include 3 alternate scroll-stopping hooks, " +
                            "scene-by-scene camera/text-on-screen cues, voiceover lines, background music mood, caption, and hashtags."
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reel_polish_ai_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BgAmoled, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate Full Script with Kruzo AI", color = BgAmoled, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}
