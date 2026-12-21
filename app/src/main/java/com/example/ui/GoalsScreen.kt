package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GoalCategory
import com.example.data.GoalItem
import com.example.data.HabitItem
import com.example.data.KruzoConfig
import com.example.data.lastNDatesIso
import com.example.data.todayIsoDate
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun GoalsScreen(
    goals: List<GoalItem>,
    habits: List<HabitItem>,
    breakingDownGoalId: String?,
    cfg: KruzoConfig,
    onCreateGoal: (String, GoalCategory, String, Boolean) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onAiBreakdown: (GoalItem) -> Unit,
    onToggleMilestone: (String, String) -> Unit,
    onAddMilestone: (String, String) -> Unit,
    onDeleteMilestone: (String, String) -> Unit,
    onStartFocusForStep: (String, String, String) -> Unit,
    onAddHabit: (String) -> Unit,
    onToggleHabitDate: (String, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Goals, 1 = Habits
    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var newHabitDraft by remember { mutableStateOf("") }

    val today = remember { todayIsoDate() }
    val last7Days = remember { lastNDatesIso(7) }
    val recentDesc = remember { last7Days.reversed() }

    val nextBestPair = remember(goals) {
        goals.firstOrNull { !it.isCompleted && it.nextMilestone != null }
            ?.let { g -> g to g.nextMilestone!! }
    }

    Scaffold(
        containerColor = BgAmoled,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showCreateGoalDialog = true },
                    containerColor = p.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("goals_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add goal")
                }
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("goals_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Goal Crusher",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleLarge
                        )
                        val doneCount = goals.count { it.isCompleted }
                        val habitsToday = habits.count { it.isDoneOn(today) }
                        Text(
                            "$doneCount/${goals.size} goals done • $habitsToday/${habits.size} habits today",
                            color = p.secondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Segmented Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardDark)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    listOf("Goals & Plans", "Daily Habits").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(if (idx == 0) "goals_tab_goals" else "goals_tab_habits")
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) p.primary else Color.Transparent)
                                .clickable { selectedTab = idx }
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else TextMuted,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (selectedTab == 0) {
                    // Next Best Action Spotlight
                    if (nextBestPair != null) {
                        val (goal, step) = nextBestPair
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(p.primary.copy(alpha = 0.22f), CardDark)
                                    )
                                )
                                .border(1.dp, p.primary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = p.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "NEXT BEST ACTION • ${goal.title.uppercase()}",
                                    color = p.secondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = step.title,
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onStartFocusForStep(goal.id, step.id, step.title) },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("next_action_focus_button")
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Focus Now")
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("next_action_done_button")
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(StatusGreen.copy(alpha = 0.16f))
                                        .border(1.dp, StatusGreen.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            onToggleMilestone(goal.id, step.id)
                                            Toast.makeText(context, "Step completed!", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = StatusGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Done", color = StatusGreen, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    if (goals.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = p.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Turn big goals into daily wins", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tap + to add a goal. Kruzo automatically breaks it into a 5-step execution plan and feeds your Next Best Action into Focus Timer.",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(goals, key = { it.id }) { goal ->
                                GoalCard(
                                    goal = goal,
                                    isGenerating = breakingDownGoalId == goal.id,
                                    accent = p.primary,
                                    accent2 = p.secondary,
                                    onAiBreakdown = { onAiBreakdown(goal) },
                                    onDeleteGoal = { onDeleteGoal(goal.id) },
                                    onToggleMilestone = { mId -> onToggleMilestone(goal.id, mId) },
                                    onAddMilestone = { title -> onAddMilestone(goal.id, title) },
                                    onDeleteMilestone = { mId -> onDeleteMilestone(goal.id, mId) },
                                    onFocusMilestone = { mId, title -> onStartFocusForStep(goal.id, mId, title) }
                                )
                            }
                            item { Spacer(Modifier.height(84.dp)) }
                        }
                    }
                } else {
                    // Habits Tab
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
                            value = newHabitDraft,
                            onValueChange = { newHabitDraft = it },
                            placeholder = { Text("Add daily habit (e.g., Study 1 hr)", color = TextMuted) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newHabitDraft.isNotBlank()) {
                                        onAddHabit(newHabitDraft)
                                        newHabitDraft = ""
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_input")
                        )
                        IconButton(
                            onClick = {
                                if (newHabitDraft.isNotBlank()) {
                                    onAddHabit(newHabitDraft)
                                    newHabitDraft = ""
                                }
                            },
                            modifier = Modifier.testTag("habit_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add habit", tint = p.primary)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (habits.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = AccentEmerald,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("Build unstoppable streaks", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Track daily habits with a 7-day dot matrix and streak counter.",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(habits, key = { it.id }) { habit ->
                                val streak = habit.currentStreak(today, recentDesc)
                                val doneToday = habit.isDoneOn(today)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(CardDark)
                                        .border(
                                            1.dp,
                                            if (doneToday) StatusGreen.copy(alpha = 0.5f) else CardBorder,
                                            RoundedCornerShape(18.dp)
                                        )
                                        .padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onToggleHabitDate(habit.id, today) },
                                            modifier = Modifier.testTag("habit_toggle_${habit.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle today",
                                                tint = if (doneToday) StatusGreen else TextMuted,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                habit.title,
                                                color = TextPrimary,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.LocalFireDepartment,
                                                    contentDescription = null,
                                                    tint = if (streak > 0) AccentEmerald else TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    "$streak day streak",
                                                    color = if (streak > 0) AccentEmerald else TextMuted,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.cd_delete),
                                                tint = TextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        last7Days.forEach { dayIso ->
                                            val checked = habit.isDoneOn(dayIso)
                                            val shortDay = remember(dayIso) { formatDayLetter(dayIso) }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onToggleHabitDate(habit.id, dayIso) }
                                                    .padding(4.dp)
                                            ) {
                                                Text(shortDay, color = TextMuted, fontSize = 10.sp)
                                                Spacer(Modifier.height(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (checked) AccentEmerald
                                                            else BgAmoled
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (dayIso == today) p.primary else CardBorder,
                                                            CircleShape
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(32.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGoalDialog) {
        CreateGoalDialog(
            accent = p.primary,
            onDismiss = { showCreateGoalDialog = false },
            onCreate = { title, cat, target, autoPlan ->
                onCreateGoal(title, cat, target, autoPlan)
                showCreateGoalDialog = false
            }
        )
    }
}

@Composable
private fun GoalCard(
    goal: GoalItem,
    isGenerating: Boolean,
    accent: Color,
    accent2: Color,
    onAiBreakdown: () -> Unit,
    onDeleteGoal: () -> Unit,
    onToggleMilestone: (String) -> Unit,
    onAddMilestone: (String) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onFocusMilestone: (String, String) -> Unit
) {
    var expanded by remember { mutableStateOf(!goal.isCompleted) }
    var stepDraft by remember { mutableStateOf("") }
    val pct = (goal.progress * 100).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardDark)
            .border(
                1.dp,
                if (goal.isCompleted) StatusGreen.copy(alpha = 0.55f) else CardBorder,
                RoundedCornerShape(20.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color(0xFF24243A),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = if (goal.isCompleted) StatusGreen else accent,
                        startAngle = -90f,
                        sweepAngle = 360f * goal.progress,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    "$pct%",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        goal.category.label.uppercase(),
                        color = AccentCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp
                    )
                    if (goal.targetDate.isNotBlank()) {
                        Text(
                            " • ${goal.targetDate}",
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }
                Text(
                    goal.title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "${goal.milestones.count { it.isDone }}/${goal.milestones.size} steps completed",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = "Toggle details",
                tint = TextMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !isGenerating, onClick = onAiBreakdown)
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent2)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent2, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isGenerating) "Planning..." else "AI 5-Step Plan",
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDeleteGoal) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete goal",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                goal.milestones.forEach { step ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = step.isDone,
                            onCheckedChange = { onToggleMilestone(step.id) },
                            colors = CheckboxDefaults.colors(checkedColor = StatusGreen, uncheckedColor = TextMuted)
                        )
                        Text(
                            text = step.title,
                            color = if (step.isDone) TextMuted else TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                        if (!step.isDone) {
                            IconButton(onClick = { onFocusMilestone(step.id, step.title) }) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Focus on this step",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteMilestone(step.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = stepDraft,
                        onValueChange = { stepDraft = it },
                        placeholder = { Text("Add milestone step...", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (stepDraft.isNotBlank()) {
                                    onAddMilestone(stepDraft)
                                    stepDraft = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (stepDraft.isNotBlank()) {
                            onAddMilestone(stepDraft)
                            stepDraft = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add step", tint = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateGoalDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onCreate: (String, GoalCategory, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GoalCategory.BUILD) }
    var autoPlan by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text("New Goal", color = TextPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What do you want to achieve?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_goal_title_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text("Target Date (optional, e.g., Jan 30)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Category", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp)
                ) {
                    GoalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoPlan = !autoPlan }
                ) {
                    Checkbox(
                        checked = autoPlan,
                        onCheckedChange = { autoPlan = it },
                        colors = CheckboxDefaults.colors(checkedColor = accent)
                    )
                    Text(
                        "Auto-generate 5-step execution plan",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onCreate(title, category, targetDate, autoPlan) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.testTag("dialog_create_goal_button")
            ) {
                Text("Create Goal", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

private fun formatDayLetter(isoDate: String): String = runCatching {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
    SimpleDateFormat("EEE", Locale.US).format(parsed!!).take(1)
}.getOrDefault("•")
