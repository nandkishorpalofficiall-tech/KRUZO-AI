package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private val Context.studyStore by preferencesDataStore("aaj_ka_plan_study_v1")

class StudyStore(private val context: Context) {

    private object Keys {
        val EXAM_TRACK = stringPreferencesKey("exam_track")
        val LANGUAGE = stringPreferencesKey("study_language")
        val LOW_DATA = booleanPreferencesKey("low_data_mode")
        val HIDE_RANK = booleanPreferencesKey("hide_rank")
        val NOTIF_ENABLED = booleanPreferencesKey("notifications_enabled")
        val QUIET_START = intPreferencesKey("quiet_hours_start")
        val QUIET_END = intPreferencesKey("quiet_hours_end")
        val REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_PLAN_DATE = stringPreferencesKey("last_completed_plan_date")
        val STREAK_REWARDS = stringSetPreferencesKey("streak_rewards_claimed")
        val LESSON_DATE = stringPreferencesKey("lesson_done_date")
        val DEADLINES_DATE = stringPreferencesKey("deadlines_checked_date")
        val POCKET_DATE = stringPreferencesKey("pocket_checked_date")
        val QUIZ_DATE = stringPreferencesKey("quiz_done_date")
        val LAST_QUIZ_SCORE = intPreferencesKey("last_quiz_score")
        val WEEKLY_DATE = stringPreferencesKey("weekly_test_done_date")
        val LAST_WEEKLY_SCORE = intPreferencesKey("last_weekly_score")
        val SURPRISE_DATE = stringPreferencesKey("daily_surprise_revealed_date")
        val QUESTIONS_ASKED = intPreferencesKey("questions_asked_count")
        val QUIZZES_DONE = intPreferencesKey("quizzes_completed_count")
        val WEEKLY_DONE = intPreferencesKey("weekly_tests_completed_count")
        val NOTES_SHARED = intPreferencesKey("notes_shared_count")
        val ANSWERS_SHARED = intPreferencesKey("answers_shared_count")
        val FREE_MOCKS = intPreferencesKey("free_mock_tests_earned")
        val FRIENDS_JOINED = intPreferencesKey("friends_joined_count")
        val REFERRAL_CODE = stringPreferencesKey("referral_code")
        val PREV_SCORE = intPreferencesKey("previous_progress_score")
        val BADGES = stringSetPreferencesKey("unlocked_badges")
        val PENDING_SURPRISE_BADGE = stringPreferencesKey("pending_surprise_badge")
        val MONTHLY_BUDGET = intPreferencesKey("monthly_budget_inr")
        val DEADLINES_JSON = stringPreferencesKey("deadlines_json")
        val EXPENSES_JSON = stringPreferencesKey("expenses_json")
        val PROTEIN_TARGET = intPreferencesKey("protein_target_grams")
        val DAILY_MESS_BUDGET = intPreferencesKey("daily_mess_budget_inr")
        val PROTEIN_LOGS_JSON = stringPreferencesKey("protein_logs_json")
        val USAGE_DATE = stringPreferencesKey("usage_date_iso")
        val VOICE_SECONDS_TODAY = intPreferencesKey("voice_seconds_today")
        val EXPORTS_TODAY = intPreferencesKey("exports_today")
    }

    val studyStateFlow: Flow<StudyState> = context.studyStore.data.map { p ->
        val track = runCatching { ExamTrack.valueOf(p[Keys.EXAM_TRACK] ?: "GENERAL") }
            .getOrDefault(ExamTrack.GENERAL)
        val lang = runCatching { StudyLanguage.valueOf(p[Keys.LANGUAGE] ?: "HINGLISH") }
            .getOrDefault(StudyLanguage.HINGLISH)
        val claimed = p[Keys.STREAK_REWARDS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        val rawDeadlines = p[Keys.DEADLINES_JSON]
        val deadlines = if (rawDeadlines == null) {
            listOf(
                ExamDeadline(title = "${track.label} Next Target", track = track, targetDateIso = defaultExamDateDaysAhead(45))
            )
        } else {
            decodeDeadlines(rawDeadlines)
        }
        StudyState(
            examTrack = track,
            language = lang,
            lowDataMode = p[Keys.LOW_DATA] ?: false,
            hideRank = p[Keys.HIDE_RANK] ?: false,
            notificationsEnabled = p[Keys.NOTIF_ENABLED] ?: true,
            quietHoursStartHour = p[Keys.QUIET_START] ?: 22,
            quietHoursEndHour = p[Keys.QUIET_END] ?: 7,
            dailyReminderHour = p[Keys.REMINDER_HOUR] ?: 18,
            streakDays = p[Keys.STREAK_DAYS] ?: 0,
            longestStreak = p[Keys.LONGEST_STREAK] ?: 0,
            lastCompletedPlanDate = p[Keys.LAST_PLAN_DATE].orEmpty(),
            streakRewardsClaimed = claimed,
            lessonDoneDate = p[Keys.LESSON_DATE].orEmpty(),
            deadlinesCheckedDate = p[Keys.DEADLINES_DATE].orEmpty(),
            pocketCheckedDate = p[Keys.POCKET_DATE].orEmpty(),
            quizDoneDate = p[Keys.QUIZ_DATE].orEmpty(),
            lastQuizScore = p[Keys.LAST_QUIZ_SCORE] ?: 0,
            weeklyTestDoneDate = p[Keys.WEEKLY_DATE].orEmpty(),
            lastWeeklyTestScore = p[Keys.LAST_WEEKLY_SCORE] ?: 0,
            dailySurpriseRevealedDate = p[Keys.SURPRISE_DATE].orEmpty(),
            questionsAskedCount = p[Keys.QUESTIONS_ASKED] ?: 0,
            quizzesCompletedCount = p[Keys.QUIZZES_DONE] ?: 0,
            weeklyTestsCompletedCount = p[Keys.WEEKLY_DONE] ?: 0,
            notesSharedCount = p[Keys.NOTES_SHARED] ?: 0,
            answersSharedCount = p[Keys.ANSWERS_SHARED] ?: 0,
            freeMockTestsEarned = p[Keys.FREE_MOCKS] ?: 0,
            friendsJoinedCount = p[Keys.FRIENDS_JOINED] ?: 0,
            referralCode = p[Keys.REFERRAL_CODE].orEmpty(),
            previousProgressScore = p[Keys.PREV_SCORE] ?: 0,
            unlockedBadgeIds = p[Keys.BADGES].orEmpty(),
            pendingSurpriseBadgeId = p[Keys.PENDING_SURPRISE_BADGE]?.ifBlank { null },
            monthlyBudgetInr = p[Keys.MONTHLY_BUDGET] ?: 3000,
            deadlines = deadlines,
            expenses = decodeExpenses(p[Keys.EXPENSES_JSON]),
            proteinTargetGrams = (p[Keys.PROTEIN_TARGET] ?: 100).coerceIn(30, 300),
            dailyMessBudgetInr = (p[Keys.DAILY_MESS_BUDGET] ?: 150).coerceIn(30, 2000),
            proteinLogs = decodeProteinLogs(p[Keys.PROTEIN_LOGS_JSON]),
            usageDateIso = p[Keys.USAGE_DATE].orEmpty(),
            voiceSecondsUsedToday = p[Keys.VOICE_SECONDS_TODAY] ?: 0,
            exportsUsedToday = p[Keys.EXPORTS_TODAY] ?: 0
        )
    }

    suspend fun ensureReferralCode(userName: String) {
        context.studyStore.edit { p ->
            if (p[Keys.REFERRAL_CODE].isNullOrBlank()) {
                p[Keys.REFERRAL_CODE] = generateReferralCode(userName)
            }
        }
    }

    suspend fun setExamTrack(track: ExamTrack) {
        context.studyStore.edit { it[Keys.EXAM_TRACK] = track.name }
    }

    suspend fun setLanguage(language: StudyLanguage) {
        context.studyStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setPrivacyToggle(key: String, value: Boolean) {
        context.studyStore.edit {
            when (key) {
                "low_data" -> it[Keys.LOW_DATA] = value
                "hide_rank" -> it[Keys.HIDE_RANK] = value
                "notifications" -> it[Keys.NOTIF_ENABLED] = value
            }
        }
    }

    suspend fun setQuietHours(startHour: Int, endHour: Int, reminderHour: Int) {
        context.studyStore.edit {
            it[Keys.QUIET_START] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END] = endHour.coerceIn(0, 23)
            it[Keys.REMINDER_HOUR] = reminderHour.coerceIn(0, 23)
        }
    }

    suspend fun markLessonDoneToday() {
        mutateWithBadges { cur ->
            val today = todayIsoDate()
            cur.copy(lessonDoneDate = today).withUpdatedStreakIfReady(today)
        }
    }

    suspend fun markDeadlinesCheckedToday() {
        mutateWithBadges { cur -> cur.copy(deadlinesCheckedDate = todayIsoDate()) }
    }

    suspend fun markPocketCheckedToday() {
        mutateWithBadges { cur ->
            val today = todayIsoDate()
            cur.copy(pocketCheckedDate = today).withUpdatedStreakIfReady(today)
        }
    }

    suspend fun recordDailyQuiz(score: Int) {
        mutateWithBadges { cur ->
            val today = todayIsoDate()
            val alreadyDone = cur.quizDoneDate == today
            val updated = cur.copy(
                quizDoneDate = today,
                lastQuizScore = score,
                quizzesCompletedCount = if (alreadyDone) cur.quizzesCompletedCount else cur.quizzesCompletedCount + 1
            )
            updated.withUpdatedStreakIfReady(today)
        }
    }

    suspend fun recordWeeklyTest(score: Int) {
        mutateWithBadges { cur ->
            cur.copy(
                weeklyTestDoneDate = todayIsoDate(),
                lastWeeklyTestScore = score,
                weeklyTestsCompletedCount = cur.weeklyTestsCompletedCount + 1
            )
        }
    }

    suspend fun recordQuestionAsked() {
        mutateWithBadges { cur -> cur.copy(questionsAskedCount = cur.questionsAskedCount + 1) }
    }

    suspend fun recordNoteShared() {
        mutateWithBadges { cur -> cur.copy(notesSharedCount = cur.notesSharedCount + 1) }
    }

    suspend fun recordAnswerShared() {
        mutateWithBadges { cur -> cur.copy(answersSharedCount = cur.answersSharedCount + 1) }
    }

    suspend fun claimStreakReward(milestoneDays: Int) {
        context.studyStore.edit { p ->
            val current = p[Keys.STREAK_REWARDS].orEmpty().toMutableSet()
            if (milestoneDays.toString() !in current) {
                current.add(milestoneDays.toString())
                p[Keys.STREAK_REWARDS] = current
                // Streak rewards give free mock tests (real learning reward!)
                val bonusMocks = when (milestoneDays) {
                    7 -> 1
                    30 -> 3
                    100 -> 10
                    else -> 1
                }
                p[Keys.FREE_MOCKS] = (p[Keys.FREE_MOCKS] ?: 0) + bonusMocks
            }
        }
    }

    suspend fun revealDailySurprise(): Boolean {
        val today = todayIsoDate()
        val currentScore = studyStateFlow.first().currentProgressScore
        var revealedNow = false
        context.studyStore.edit { p ->
            val already = p[Keys.SURPRISE_DATE]
            if (already == today) return@edit
            p[Keys.SURPRISE_DATE] = today
            p[Keys.PREV_SCORE] = currentScore
            // Clear pending surprise badge after revealing
            p.remove(Keys.PENDING_SURPRISE_BADGE)
            revealedNow = true
        }
        return revealedNow
    }

    suspend fun setMonthlyBudget(amountInr: Int) {
        context.studyStore.edit {
            it[Keys.MONTHLY_BUDGET] = amountInr.coerceIn(100, 100000)
        }
    }

    suspend fun addExpense(label: String, amountInr: Int) {
        if (amountInr <= 0) return
        val clean = label.trim().ifBlank { "Study expense" }
        context.studyStore.edit { p ->
            val list = decodeExpenses(p[Keys.EXPENSES_JSON]).toMutableList()
            list.add(0, PocketExpense(label = clean, amountInr = amountInr))
            p[Keys.EXPENSES_JSON] = encodeExpenses(list.take(60))
            p[Keys.POCKET_DATE] = todayIsoDate()
        }
    }

    suspend fun deleteExpense(id: String) {
        context.studyStore.edit { p ->
            val filtered = decodeExpenses(p[Keys.EXPENSES_JSON]).filterNot { it.id == id }
            p[Keys.EXPENSES_JSON] = encodeExpenses(filtered)
        }
    }

    suspend fun addDeadline(title: String, track: ExamTrack, targetDateIso: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        context.studyStore.edit { p ->
            val list = decodeDeadlines(p[Keys.DEADLINES_JSON]).toMutableList()
            list.add(ExamDeadline(title = clean, track = track, targetDateIso = targetDateIso.trim()))
            p[Keys.DEADLINES_JSON] = encodeDeadlines(list.sortedBy { it.targetDateIso })
        }
    }

    suspend fun deleteDeadline(id: String) {
        context.studyStore.edit { p ->
            val filtered = decodeDeadlines(p[Keys.DEADLINES_JSON]).filterNot { it.id == id }
            p[Keys.DEADLINES_JSON] = encodeDeadlines(filtered)
        }
    }

    suspend fun setProteinTarget(grams: Int) {
        context.studyStore.edit { it[Keys.PROTEIN_TARGET] = grams.coerceIn(30, 300) }
    }

    suspend fun setDailyMessBudget(amountInr: Int) {
        context.studyStore.edit { it[Keys.DAILY_MESS_BUDGET] = amountInr.coerceIn(30, 2000) }
    }

    suspend fun addProteinLog(entry: ProteinLogEntry) {
        if (entry.proteinGrams <= 0) return
        context.studyStore.edit { p ->
            val list = decodeProteinLogs(p[Keys.PROTEIN_LOGS_JSON]).toMutableList()
            list.add(0, entry)
            p[Keys.PROTEIN_LOGS_JSON] = encodeProteinLogs(list.take(120))
        }
    }

    suspend fun deleteProteinLog(id: String) {
        context.studyStore.edit { p ->
            val filtered = decodeProteinLogs(p[Keys.PROTEIN_LOGS_JSON]).filterNot { it.id == id }
            p[Keys.PROTEIN_LOGS_JSON] = encodeProteinLogs(filtered)
        }
    }

    suspend fun clearTodayProteinLogs() {
        val today = todayIsoDate()
        context.studyStore.edit { p ->
            val filtered = decodeProteinLogs(p[Keys.PROTEIN_LOGS_JSON]).filterNot { it.dateIso == today }
            p[Keys.PROTEIN_LOGS_JSON] = encodeProteinLogs(filtered)
        }
    }

    suspend fun recordVoiceUsageSeconds(seconds: Int) {
        if (seconds <= 0) return
        val today = todayIsoDate()
        context.studyStore.edit { p ->
            val current = if (p[Keys.USAGE_DATE] == today) p[Keys.VOICE_SECONDS_TODAY] ?: 0 else 0
            val exports = if (p[Keys.USAGE_DATE] == today) p[Keys.EXPORTS_TODAY] ?: 0 else 0
            p[Keys.USAGE_DATE] = today
            p[Keys.VOICE_SECONDS_TODAY] = (current + seconds).coerceAtMost(86_400)
            p[Keys.EXPORTS_TODAY] = exports
        }
    }

    suspend fun recordAiExport() {
        val today = todayIsoDate()
        context.studyStore.edit { p ->
            val currentExports = if (p[Keys.USAGE_DATE] == today) p[Keys.EXPORTS_TODAY] ?: 0 else 0
            val voiceSecs = if (p[Keys.USAGE_DATE] == today) p[Keys.VOICE_SECONDS_TODAY] ?: 0 else 0
            p[Keys.USAGE_DATE] = today
            p[Keys.VOICE_SECONDS_TODAY] = voiceSecs
            p[Keys.EXPORTS_TODAY] = (currentExports + 1).coerceAtMost(500)
        }
    }

    suspend fun wipeStudyData() {
        context.studyStore.edit { it.clear() }
    }

    private suspend fun mutateWithBadges(transform: (StudyState) -> StudyState) {
        val before = studyStateFlow.first()
        val after = transform(before)
        val newBadges = evaluateUnlockedBadges(after)
        val freshlyUnlocked = (newBadges - before.unlockedBadgeIds).firstOrNull()

        context.studyStore.edit { p ->
            p[Keys.LESSON_DATE] = after.lessonDoneDate
            p[Keys.DEADLINES_DATE] = after.deadlinesCheckedDate
            p[Keys.POCKET_DATE] = after.pocketCheckedDate
            p[Keys.QUIZ_DATE] = after.quizDoneDate
            p[Keys.LAST_QUIZ_SCORE] = after.lastQuizScore
            p[Keys.QUIZZES_DONE] = after.quizzesCompletedCount
            p[Keys.WEEKLY_DATE] = after.weeklyTestDoneDate
            p[Keys.LAST_WEEKLY_SCORE] = after.lastWeeklyTestScore
            p[Keys.WEEKLY_DONE] = after.weeklyTestsCompletedCount
            p[Keys.QUESTIONS_ASKED] = after.questionsAskedCount
            p[Keys.NOTES_SHARED] = after.notesSharedCount
            p[Keys.ANSWERS_SHARED] = after.answersSharedCount
            p[Keys.STREAK_DAYS] = after.streakDays
            p[Keys.LONGEST_STREAK] = after.longestStreak
            p[Keys.LAST_PLAN_DATE] = after.lastCompletedPlanDate
            p[Keys.BADGES] = newBadges
            if (freshlyUnlocked != null) {
                val badgeEnum = StudyBadge.entries.firstOrNull { it.id == freshlyUnlocked }
                if (badgeEnum?.isSurprise == true) {
                    p[Keys.PENDING_SURPRISE_BADGE] = freshlyUnlocked
                }
            }
        }
    }

    private fun StudyState.withUpdatedStreakIfReady(todayIso: String): StudyState {
        if (!isDailyPlanCompleteToday || lastCompletedPlanDate == todayIso) return this
        val yesterdayIso = runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            fmt.format(cal.time)
        }.getOrDefault("")
        val nextStreak = if (lastCompletedPlanDate == yesterdayIso) streakDays + 1 else 1
        return copy(
            streakDays = nextStreak,
            longestStreak = maxOf(longestStreak, nextStreak),
            lastCompletedPlanDate = todayIso
        )
    }

    private fun decodeDeadlines(raw: String?): List<ExamDeadline> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ExamDeadline(
                id = o.optString("id", UUID.randomUUID().toString()),
                title = o.optString("t"),
                track = runCatching { ExamTrack.valueOf(o.optString("tr", "GENERAL")) }.getOrDefault(ExamTrack.GENERAL),
                targetDateIso = o.optString("d")
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeDeadlines(list: List<ExamDeadline>): String {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("t", d.title)
                put("tr", d.track.name)
                put("d", d.targetDateIso)
            })
        }
        return arr.toString()
    }

    private fun decodeExpenses(raw: String?): List<PocketExpense> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PocketExpense(
                id = o.optString("id", UUID.randomUUID().toString()),
                label = o.optString("l"),
                amountInr = o.optInt("a", 0),
                dateIso = o.optString("d", todayIsoDate())
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeExpenses(list: List<PocketExpense>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("l", e.label)
                put("a", e.amountInr)
                put("d", e.dateIso)
            })
        }
        return arr.toString()
    }

    private fun decodeProteinLogs(raw: String?): List<ProteinLogEntry> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ProteinLogEntry(
                id = o.optString("id", UUID.randomUUID().toString()),
                foodName = o.optString("n"),
                servingLabel = o.optString("s"),
                proteinGrams = o.optInt("p", 0),
                costInr = o.optInt("c", 0),
                dateIso = o.optString("d", todayIsoDate()),
                timeLabel = o.optString("t")
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeProteinLogs(list: List<ProteinLogEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("n", e.foodName)
                put("s", e.servingLabel)
                put("p", e.proteinGrams)
                put("c", e.costInr)
                put("d", e.dateIso)
                put("t", e.timeLabel)
            })
        }
        return arr.toString()
    }
}
