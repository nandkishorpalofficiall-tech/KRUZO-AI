package com.example.ui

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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExamDeadline
import com.example.data.ExamTrack
import com.example.data.KruzoConfig
import com.example.data.QuizQuestion
import com.example.data.StudyCurriculum
import com.example.data.StudyState
import com.example.data.defaultExamDateDaysAhead
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun TodayLessonScreen(
    cfg: KruzoConfig,
    study: StudyState,
    onMarkDone: () -> Unit,
    onStartTimer: () -> Unit,
    onPracticeWithAi: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    val lesson = remember(study.examTrack, study.todayIso) {
        StudyCurriculum.lessonForToday(study.examTrack, study.todayIso)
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text("Aaj ka 25-Min Lesson", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${study.examTrack.label} • Finish line defined",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.cardTint)
                    .border(1.dp, p.primary.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = p.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${lesson.durationMinutes} MIN • ${lesson.track.label}",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(lesson.title, color = TextPrimary, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(lesson.introHinglish, color = TextMuted, style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(Modifier.height(16.dp))
            Text("3 Key Takeaways", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            lesson.keyPoints.forEachIndexed { idx, point ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardDark)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(p.primary.copy(alpha = 0.18f))
                    ) {
                        Text("${idx + 1}", color = p.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(point, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onStartTimer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("lesson_timer_button")
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("25m Timer")
                }
                OutlinedButton(
                    onClick = { onPracticeWithAi(lesson.quickPracticePrompt) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("lesson_practice_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI")
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    onMarkDone()
                    Toast.makeText(context, "Lesson complete! Shabash ✅", Toast.LENGTH_SHORT).show()
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (study.isLessonDoneToday) StatusGreen else p.primary
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("lesson_mark_done_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (study.isLessonDoneToday) "Lesson Done for Today ✅" else "Mark Lesson Done ✅",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DailyQuizScreen(
    cfg: KruzoConfig,
    study: StudyState,
    isWeeklyTest: Boolean,
    onFinishQuiz: (Int) -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val questions: List<QuizQuestion> = remember(study.examTrack, study.todayIso, isWeeklyTest) {
        if (isWeeklyTest) StudyCurriculum.weeklyTestForTrack(study.examTrack)
        else StudyCurriculum.dailyQuizForToday(study.examTrack, study.todayIso)
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isWeeklyTest) "Weekly Mock Test" else "5-Question Hinglish Quiz",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        if (finished) "Session finished!" else "Sawal ${currentIndex + 1} / ${questions.size} • ${study.examTrack.label}",
                        color = p.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { if (finished) 1f else (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (finished) StatusGreen else p.primary,
                trackColor = CardDark
            )

            Spacer(Modifier.height(18.dp))

            if (finished) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(p.cardTint)
                        .border(1.dp, StatusGreen.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .padding(24.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusGreen,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isWeeklyTest) "Weekly Test Complete ✅" else "Done for today ✅",
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Score: $score / ${questions.size}",
                        color = StatusGreen,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            score == questions.size -> "Zabardast! Topper Mode energy. Aaj ka session khatam — ab guilt-free break lo!"
                            score >= (questions.size * 0.6).toInt() -> "Bahut badhiya progress! Consistent rehna hi asli trick hai."
                            else -> "Achhi koshish! Jo galat hua uska concept revise karo aur kal phir try karna."
                        },
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quiz_done_home_button")
                    ) {
                        Text("Back to Aaj ka Plan", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                val q = questions[currentIndex]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardDark)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(q.track.label.uppercase(), color = AccentCyan, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(q.question, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(14.dp))

                q.options.forEachIndexed { idx, opt ->
                    val isSelected = selectedOption == idx
                    val isCorrect = idx == q.correctIndex
                    val bgColor = when {
                        selectedOption == null -> CardDark
                        isCorrect -> StatusGreen.copy(alpha = 0.18f)
                        isSelected && !isCorrect -> StatusRed.copy(alpha = 0.18f)
                        else -> CardDark
                    }
                    val borderColor = when {
                        selectedOption == null -> CardBorder
                        isCorrect -> StatusGreen
                        isSelected && !isCorrect -> StatusRed
                        else -> CardBorder
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .testTag("quiz_option_$idx")
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                            .clickable(enabled = selectedOption == null) {
                                selectedOption = idx
                                if (idx == q.correctIndex) score++
                            }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "${('A' + idx)}.  $opt",
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                if (selectedOption != null) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.cardTint)
                            .border(1.dp, p.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (selectedOption == q.correctIndex) "Sahi jawab! ✅" else "Samjho kyun:",
                            color = if (selectedOption == q.correctIndex) StatusGreen else p.secondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(q.explanation, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (currentIndex < questions.lastIndex) {
                                currentIndex++
                                selectedOption = null
                            } else {
                                onFinishQuiz(score)
                                finished = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text(
                            if (currentIndex < questions.lastIndex) "Next Sawal" else "Finish • Done for today ✅",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DeadlinesAndPocketScreen(
    cfg: KruzoConfig,
    study: StudyState,
    initialTab: Int,
    onAddDeadline: (String, ExamTrack, String) -> Unit,
    onDeleteDeadline: (String) -> Unit,
    onMarkDeadlinesChecked: () -> Unit,
    onSetBudget: (Int) -> Unit,
    onAddExpense: (String, Int) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onMarkPocketChecked: () -> Unit,
    onBack: () -> Unit
) {
    val p = cfg.palette
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(initialTab) } // 0 = Deadlines, 1 = Pocket Money

    var deadlineTitle by remember { mutableStateOf("") }
    var deadlineDate by remember { mutableStateOf(defaultExamDateDaysAhead(30)) }
    var deadlineTrack by remember { mutableStateOf(study.examTrack) }

    var budgetInput by remember(study.monthlyBudgetInr) { mutableStateOf(study.monthlyBudgetInr.toString()) }
    var expLabel by remember { mutableStateOf("") }
    var expAmt by remember { mutableStateOf("") }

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
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("deadlines_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
                }
                Text("Exams & Pocket Money", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                listOf("Exam Countdown", "Pocket Money ₹").forEachIndexed { idx, label ->
                    val active = tab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) p.primary else Color.Transparent)
                            .clickable { tab = idx }
                    ) {
                        Text(label, color = if (active) Color.White else TextMuted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CardDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Text("Add Exam / Assignment Deadline", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deadlineTitle,
                                onValueChange = { deadlineTitle = it },
                                label = { Text("Title (e.g., Midterm Exam)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = p.primary,
                                    unfocusedBorderColor = CardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deadlineDate,
                                onValueChange = { deadlineDate = it },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (deadlineTitle.isNotBlank() && deadlineDate.isNotBlank()) {
                                            onAddDeadline(deadlineTitle, deadlineTrack, deadlineDate)
                                            deadlineTitle = ""
                                        }
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = p.primary,
                                    unfocusedBorderColor = CardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 6.dp)
                            ) {
                                ExamTrack.entries.forEach { t ->
                                    FilterChip(
                                        selected = deadlineTrack == t,
                                        onClick = { deadlineTrack = t },
                                        label = { Text(t.label) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (deadlineTitle.isNotBlank() && deadlineDate.isNotBlank()) {
                                        onAddDeadline(deadlineTitle, deadlineTrack, deadlineDate)
                                        deadlineTitle = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Deadline", color = Color.White)
                            }
                        }
                    }

                    items(study.deadlines, key = { it.id }) { d ->
                        val daysLeft = d.daysRemaining(study.todayIso)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AccentCyan)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                Text("${d.track.label} • ${d.targetDateIso}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = when {
                                    daysLeft == null -> d.targetDateIso
                                    daysLeft < 0 -> "Passed"
                                    daysLeft == 0 -> "Today!"
                                    else -> "$daysLeft d"
                                },
                                color = if (daysLeft != null && daysLeft in 0..14) StatusRed else p.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDeleteDeadline(d.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                onMarkDeadlinesChecked()
                                Toast.makeText(context, "Deadlines checked ✅", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Mark Deadlines Checked Today ✅", color = Color.White)
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(p.cardTint)
                                .border(1.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = AccentEmerald)
                                Spacer(Modifier.width(8.dp))
                                Text("Monthly Pocket Money Check", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "₹${study.remainingBudgetInr} left",
                                color = if (study.remainingBudgetInr >= 0) AccentEmerald else StatusRed,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                "Spent ₹${study.spentThisMonthInr} of ₹${study.monthlyBudgetInr} this month",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = budgetInput,
                                    onValueChange = { budgetInput = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Monthly Budget (₹)") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            budgetInput.toIntOrNull()?.let {
                                                onSetBudget(it)
                                                Toast.makeText(context, "Budget updated", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = {
                                    budgetInput.toIntOrNull()?.let {
                                        onSetBudget(it)
                                        Toast.makeText(context, "Budget updated", Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Text("Set")
                                }
                            }
                        }
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = expLabel,
                                onValueChange = { expLabel = it },
                                label = { Text("Item (chai, xerox, book)") },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = expAmt,
                                onValueChange = { expAmt = it.filter { ch -> ch.isDigit() } },
                                label = { Text("₹") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val amt = expAmt.toIntOrNull()
                                        if (amt != null && amt > 0) {
                                            onAddExpense(expLabel, amt)
                                            expLabel = ""
                                            expAmt = ""
                                        }
                                    }
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                            IconButton(onClick = {
                                val amt = expAmt.toIntOrNull()
                                if (amt != null && amt > 0) {
                                    onAddExpense(expLabel, amt)
                                    expLabel = ""
                                    expAmt = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add expense", tint = p.primary)
                            }
                        }
                    }

                    items(study.expenses, key = { it.id }) { e ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(e.dateIso, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("-₹${e.amountInr}", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { onDeleteExpense(e.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                onMarkPocketChecked()
                                Toast.makeText(context, "Pocket-money check done ✅", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Pocket-Money Check Done Today ✅", color = Color.White)
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
