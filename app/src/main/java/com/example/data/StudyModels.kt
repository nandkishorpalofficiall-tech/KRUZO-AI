package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class ExamTrack(val label: String, val badgeName: String, val defaultSubject: String) {
    GENERAL("General", "Focus Sprint", "Physics & Maths"),
    NEET("NEET", "NEET Focus", "Biology & Chemistry"),
    UPSC("UPSC", "UPSC Prep", "Polity & Current Affairs"),
    BOARDS("Boards", "Class 10/12", "NCERT Core"),
    COLLEGE("College", "Semester", "CS & Aptitude")
}

enum class StudyLanguage(val label: String, val speechLocale: String) {
    HINGLISH("Hinglish", "en-IN"),
    ENGLISH("English", "en-IN"),
    HINDI("Hindi", "hi-IN")
}

enum class StudyBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val isSurprise: Boolean = false
) {
    PEHLA_KADAM("pehla_kadam", "Pehla Kadam", "Completed your first lesson, quiz, or question"),
    SAWAL_SHOOTER("sawal_shooter", "Sawal Shooter", "Solved or asked 100 sawal", isSurprise = true),
    STREAK_MASTER("streak_master", "Streak Master", "Reached 7, 30, or 100 din learning streak"),
    REVISION_ROYAL("revision_royal", "Revision King/Queen", "Finished 5 daily quizzes or weekly tests"),
    MENTOR("mentor", "Mentor", "Shared 3+ helpful notes or answers", isSurprise = true),
    TOPPER_MODE("topper_mode", "Topper Mode", "Scored 5/5 in daily quiz or 90%+ in weekly test", isSurprise = true)
}

data class ExamDeadline(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val track: ExamTrack = ExamTrack.GENERAL,
    val targetDateIso: String // yyyy-MM-dd
) {
    fun daysRemaining(todayIso: String = todayIsoDate()): Int? = runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = fmt.parse(todayIso) ?: return null
        val end = fmt.parse(targetDateIso) ?: return null
        val diffMs = end.time - start.time
        (diffMs / (1000L * 60 * 60 * 24)).toInt()
    }.getOrNull()
}

data class PocketExpense(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val amountInr: Int,
    val dateIso: String = todayIsoDate()
)

data class QuizQuestion(
    val id: String,
    val track: ExamTrack,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class DailyLesson(
    val title: String,
    val track: ExamTrack,
    val durationMinutes: Int = 25,
    val introHinglish: String,
    val keyPoints: List<String>,
    val quickPracticePrompt: String
)

data class StudyState(
    val examTrack: ExamTrack = ExamTrack.GENERAL,
    val language: StudyLanguage = StudyLanguage.HINGLISH,
    val lowDataMode: Boolean = false,
    val hideRank: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7,
    val dailyReminderHour: Int = 18,
    val streakDays: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletedPlanDate: String = "",
    val streakRewardsClaimed: Set<Int> = emptySet(),
    val lessonDoneDate: String = "",
    val deadlinesCheckedDate: String = "",
    val pocketCheckedDate: String = "",
    val quizDoneDate: String = "",
    val lastQuizScore: Int = 0,
    val weeklyTestDoneDate: String = "",
    val lastWeeklyTestScore: Int = 0,
    val dailySurpriseRevealedDate: String = "",
    val questionsAskedCount: Int = 0,
    val quizzesCompletedCount: Int = 0,
    val weeklyTestsCompletedCount: Int = 0,
    val notesSharedCount: Int = 0,
    val answersSharedCount: Int = 0,
    val freeMockTestsEarned: Int = 0,
    val friendsJoinedCount: Int = 0,
    val referralCode: String = "",
    val previousProgressScore: Int = 0,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val pendingSurpriseBadgeId: String? = null,
    val monthlyBudgetInr: Int = 3000,
    val deadlines: List<ExamDeadline> = emptyList(),
    val expenses: List<PocketExpense> = emptyList(),
    val proteinTargetGrams: Int = 100,
    val dailyMessBudgetInr: Int = 150,
    val proteinLogs: List<ProteinLogEntry> = emptyList(),
    val usageDateIso: String = "",
    val voiceSecondsUsedToday: Int = 0,
    val exportsUsedToday: Int = 0
) {
    val todayIso: String get() = todayIsoDate()
    val todayProteinLogs: List<ProteinLogEntry>
        get() = proteinLogs.filter { it.dateIso == todayIso }
    val todayProteinGrams: Int
        get() = todayProteinLogs.sumOf { it.proteinGrams }
    val todayProteinCostInr: Int
        get() = todayProteinLogs.sumOf { it.costInr }
    val effectiveVoiceSecondsToday: Int
        get() = if (usageDateIso == todayIso) voiceSecondsUsedToday else 0
    val effectiveExportsToday: Int
        get() = if (usageDateIso == todayIso) exportsUsedToday else 0
    val isLessonDoneToday: Boolean get() = lessonDoneDate == todayIso
    val isDeadlinesCheckedToday: Boolean get() = deadlinesCheckedDate == todayIso
    val isPocketCheckedToday: Boolean get() = pocketCheckedDate == todayIso
    val isQuizDoneToday: Boolean get() = quizDoneDate == todayIso
    val isDailyPlanCompleteToday: Boolean
        get() = isLessonDoneToday && isPocketCheckedToday && isQuizDoneToday

    val completedStepsToday: Int
        get() = listOf(isLessonDoneToday, isDeadlinesCheckedToday, isPocketCheckedToday, isQuizDoneToday)
            .count { it }

    val isSurpriseRevealedToday: Boolean
        get() = dailySurpriseRevealedDate == todayIso

    // Real learning progress score (NO hours-spent formula!)
    val currentProgressScore: Int
        get() = (quizzesCompletedCount * 20) +
            (weeklyTestsCompletedCount * 50) +
            (questionsAskedCount * 2) +
            (notesSharedCount * 10) +
            (answersSharedCount * 10) +
            (streakDays * 15)

    val progressDelta: Int
        get() = (currentProgressScore - previousProgressScore).coerceAtLeast(0)

    val totalStudentsHelped: Int
        get() = notesSharedCount + answersSharedCount

    val monthPrefix: String
        get() = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    val spentThisMonthInr: Int
        get() = expenses.filter { it.dateIso.startsWith(monthPrefix) }.sumOf { it.amountInr }

    val remainingBudgetInr: Int
        get() = monthlyBudgetInr - spentThisMonthInr

    val nextStreakMilestone: Int
        get() = when {
            streakDays < 7 -> 7
            streakDays < 30 -> 30
            streakDays < 100 -> 100
            else -> ((streakDays / 50) + 1) * 50
        }

    fun badgeProgress(badge: StudyBadge): Pair<Int, Int> = when (badge) {
        StudyBadge.PEHLA_KADAM -> {
            val done = if (questionsAskedCount > 0 || quizzesCompletedCount > 0 || isLessonDoneToday) 1 else 0
            done to 1
        }
        StudyBadge.SAWAL_SHOOTER -> questionsAskedCount.coerceAtMost(100) to 100
        StudyBadge.STREAK_MASTER -> streakDays.coerceAtMost(7) to 7
        StudyBadge.REVISION_ROYAL -> (quizzesCompletedCount + weeklyTestsCompletedCount).coerceAtMost(5) to 5
        StudyBadge.MENTOR -> totalStudentsHelped.coerceAtMost(3) to 3
        StudyBadge.TOPPER_MODE -> {
            val achieved = if (lastQuizScore >= 5 || lastWeeklyTestScore >= 9) 1 else 0
            achieved to 1
        }
    }
}

fun evaluateUnlockedBadges(state: StudyState): Set<String> {
    val unlocked = state.unlockedBadgeIds.toMutableSet()
    if (state.questionsAskedCount >= 1 || state.quizzesCompletedCount >= 1 || state.isLessonDoneToday) {
        unlocked.add(StudyBadge.PEHLA_KADAM.id)
    }
    if (state.questionsAskedCount >= 100) {
        unlocked.add(StudyBadge.SAWAL_SHOOTER.id)
    }
    if (state.streakDays >= 7 || state.longestStreak >= 7) {
        unlocked.add(StudyBadge.STREAK_MASTER.id)
    }
    if ((state.quizzesCompletedCount + state.weeklyTestsCompletedCount) >= 5) {
        unlocked.add(StudyBadge.REVISION_ROYAL.id)
    }
    if (state.totalStudentsHelped >= 3) {
        unlocked.add(StudyBadge.MENTOR.id)
    }
    if (state.lastQuizScore >= 5 || state.lastWeeklyTestScore >= 9) {
        unlocked.add(StudyBadge.TOPPER_MODE.id)
    }
    return unlocked
}

fun generateReferralCode(userName: String): String {
    val prefix = userName.filter { it.isLetterOrDigit() }.uppercase(Locale.US).take(4).ifEmpty { "AAJK" }
    val num = abs(userName.hashCode() % 900) + 100
    return "$prefix$num"
}

fun defaultExamDateDaysAhead(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun formatQuietHour(hour24: Int): String {
    val h = ((hour24 % 24) + 24) % 24
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}

object StudyCurriculum {

    fun lessonForToday(track: ExamTrack, dateIso: String = todayIsoDate()): DailyLesson {
        val lessons = lessonsByTrack[track].orEmpty()
        val idx = abs(dateIso.hashCode()) % lessons.size.coerceAtLeast(1)
        return lessons[idx]
    }

    fun dailyQuizForToday(track: ExamTrack, dateIso: String = todayIsoDate()): List<QuizQuestion> {
        val pool = quizBank.filter { it.track == track } + quizBank.filter { it.track != track }
        val shift = abs(dateIso.hashCode()) % pool.size.coerceAtLeast(1)
        val rotated = pool.drop(shift) + pool.take(shift)
        return rotated.take(5)
    }

    fun weeklyTestForTrack(track: ExamTrack): List<QuizQuestion> {
        val primary = quizBank.filter { it.track == track }
        val secondary = quizBank.filter { it.track != track }
        return (primary + secondary).take(10)
    }

    private val lessonsByTrack: Map<ExamTrack, List<DailyLesson>> = mapOf(
        ExamTrack.GENERAL to listOf(
            DailyLesson(
                title = "Kinematics: Free Fall & Stopping Distance",
                track = ExamTrack.GENERAL,
                introHinglish = "Aaj ke 25 min mein stopping distance aur v² = u² + 2as ke sabse common concept traps clear karenge.",
                keyPoints = listOf(
                    "Stopping distance speed ke square ke proportional hota hai (d ∝ u²).",
                    "Free fall mein upward aur downward journey ka time symmetric hota hai (air drag zero maan kar).",
                    "Graph questions mein slope = velocity (x-t) aur area = displacement (v-t) check karo."
                ),
                quickPracticePrompt = "Mujhe Kinematics ke 3 tricky MCQs Hinglish solution ke saath do."
            ),
            DailyLesson(
                title = "Quadratic Equations: Sum & Product of Roots",
                track = ExamTrack.GENERAL,
                introHinglish = "Vieta's formulas se lambe quadratic calculations 20 second mein solve ho jaate hain.",
                keyPoints = listOf(
                    "ax² + bx + c = 0 ke liye α + β = -b/a aur αβ = c/a.",
                    "Nature of roots hamesha Discriminant D = b² - 4ac se decide karo.",
                    "Common root condition mein dono equations ko subtract karke x eliminate karna fast hota hai."
                ),
                quickPracticePrompt = "Give me 3 quadratic equations practice doubts solved in Hinglish."
            )
        ),
        ExamTrack.NEET to listOf(
            DailyLesson(
                title = "Cell Division: Mitosis vs Meiosis",
                track = ExamTrack.NEET,
                introHinglish = "NCERT ki ye lines NEET mein har saal repeat hoti hain — aaj ek baar pakka kar lete hain.",
                keyPoints = listOf(
                    "Crossing over Pachytene stage (Prophase I) mein hota hai — enzyme: Recombinase.",
                    "Metaphase mein chromosomes equatorial plate par align hote hain (best stage for morphology).",
                    "Anaphase I mein homologous chromosomes separate hote hain, sister chromatids nahi."
                ),
                quickPracticePrompt = "Mujhe Cell Division ke 5 NCERT line-based NEET MCQs Hinglish mein pucho."
            ),
            DailyLesson(
                title = "Chemical Bonding: VSEPR Shapes",
                track = ExamTrack.NEET,
                introHinglish = "Steric number trick se hybridization aur molecular shape bina ratte nikaalo.",
                keyPoints = listOf(
                    "Steric number = bond pairs + lone pairs on central atom.",
                    "Lone pair–lone pair repulsion sabse zyada hota hai, isliye H₂O ka angle 104.5° ho jata hai.",
                    "SF₄ seesaw, ClF₃ T-shaped, aur XeF₂ linear geometry banata hai."
                ),
                quickPracticePrompt = "Explain VSEPR shapes with short Hinglish memory tricks for NEET."
            )
        ),
        ExamTrack.UPSC to listOf(
            DailyLesson(
                title = "Polity: Fundamental Rights (Articles 12–35)",
                track = ExamTrack.UPSC,
                introHinglish = "Laxmikanth ka sabse high-yield chapter — aaj writs aur Article 19/21 ko crisp karte hain.",
                keyPoints = listOf(
                    "Article 32 (Supreme Court) aur Article 226 (High Court) se 5 writs issue hoti hain.",
                    "Right to Equality (14–18), Freedom (19–22), aur Constitutional Remedies (32) Prelims favourites hain.",
                    "Emergency ke time Article 20 aur 21 kabhi suspend nahi hote (44th Amendment)."
                ),
                quickPracticePrompt = "Give me 3 UPSC Prelims statement-based questions on Fundamental Rights in Hinglish."
            )
        ),
        ExamTrack.BOARDS to listOf(
            DailyLesson(
                title = "Electricity: Ohm's Law & Series/Parallel",
                track = ExamTrack.BOARDS,
                introHinglish = "Full marks laane ke liye formula, unit aur diagram teenon saaf likhna zaroori hai.",
                keyPoints = listOf(
                    "V = IR; SI unit of resistance Ohm (Ω) hai.",
                    "Series mein current same rehta hai; Parallel mein voltage same rehta hai.",
                    "Power P = VI = I²R = V²/R — numericals mein units pehle check karo."
                ),
                quickPracticePrompt = "Solve 3 important Class 10/12 Board Electricity numericals step-by-step in Hinglish."
            )
        ),
        ExamTrack.COLLEGE to listOf(
            DailyLesson(
                title = "DSA Basics: HashMap & Two Pointers",
                track = ExamTrack.COLLEGE,
                introHinglish = "Placements aur semester exams mein ye 2 patterns 40% coding questions solve kar dete hain.",
                keyPoints = listOf(
                    "O(n²) nested loop ko HashMap lookup se aksar O(n) mein la sakte ho.",
                    "Sorted array pairs ke liye Two Pointers (left + right) O(1) space leta hai.",
                    "Code likhne se pehle empty input aur duplicate edge cases check karo."
                ),
                quickPracticePrompt = "Explain Two Sum and Two Pointers pattern in simple Hinglish for college placements."
            )
        )
    )

    private val quizBank: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "j1",
            track = ExamTrack.GENERAL,
            question = "Agar car ki initial speed double kar dein (same braking force), toh stopping distance kitna hoga?",
            options = listOf("Same rahega", "2x (double)", "4x (char guna)", "Half ho jayega"),
            correctIndex = 2,
            explanation = "Formula v² = u² - 2as ke hisaab se stopping distance s = u²/2a hota hai. Speed 2x hui toh distance 4x hoga."
        ),
        QuizQuestion(
            id = "j2",
            track = ExamTrack.GENERAL,
            question = "Equation x² - 7x + 12 = 0 ke roots ka sum aur product kya hoga?",
            options = listOf("Sum 7, Product 12", "Sum -7, Product 12", "Sum 12, Product 7", "Sum 7, Product -12"),
            correctIndex = 0,
            explanation = "Sum = -b/a = 7 aur Product = c/a = 12 (roots 3 aur 4 hain)."
        ),
        QuizQuestion(
            id = "j3",
            track = ExamTrack.GENERAL,
            question = "v-t graph ke neeche ka area kya represent karta hai?",
            options = listOf("Acceleration", "Displacement", "Force", "Jerk"),
            correctIndex = 1,
            explanation = "Velocity × Time = Displacement, isliye v-t graph ka area displacement deta hai."
        ),
        QuizQuestion(
            id = "n1",
            track = ExamTrack.NEET,
            question = "Meiosis I mein crossing over kis substage mein hota hai?",
            options = listOf("Leptotene", "Zygotene", "Pachytene", "Diakinesis"),
            correctIndex = 2,
            explanation = "Crossing over Prophase I ke Pachytene stage mein recombinase enzyme ki help se hota hai."
        ),
        QuizQuestion(
            id = "n2",
            track = ExamTrack.NEET,
            question = "H₂O molecule ki geometry VSEPR ke hisaab se kya hai?",
            options = listOf("Linear", "Bent (V-shape)", "Trigonal planar", "Tetrahedral linear"),
            correctIndex = 1,
            explanation = "Oxygen par 2 bond pairs aur 2 lone pairs hain, jiske repulsion se shape bent aur angle ~104.5° hota hai."
        ),
        QuizQuestion(
            id = "n3",
            track = ExamTrack.NEET,
            question = "Mitochondria ko powerhouse of the cell kyun kehte hain?",
            options = listOf("DNA banata hai", "ATP generate karta hai", "Lipids store karta hai", "Cell wall banata hai"),
            correctIndex = 1,
            explanation = "Aerobic respiration se ATP (energy currency) mitochondria mein banta hai."
        ),
        QuizQuestion(
            id = "u1",
            track = ExamTrack.UPSC,
            question = "National Emergency ke time kaun se do Fundamental Rights suspend NAHI ho sakte?",
            options = listOf("Art 14 & 15", "Art 19 & 22", "Art 20 & 21", "Art 25 & 26"),
            correctIndex = 2,
            explanation = "44th Constitutional Amendment ke baad Article 20 aur 21 emergency mein bhi protected rehte hain."
        ),
        QuizQuestion(
            id = "u2",
            track = ExamTrack.UPSC,
            question = "Supreme Court Fundamental Rights bachane ke liye kis Article ke under writs issue karta hai?",
            options = listOf("Article 226", "Article 32", "Article 124", "Article 14"),
            correctIndex = 1,
            explanation = "Article 32 Supreme Court ko aur Article 226 High Courts ko writ jurisdiction deta hai."
        ),
        QuizQuestion(
            id = "b1",
            track = ExamTrack.BOARDS,
            question = "Parallel connection of resistors mein kaun si quantity same rehti hai?",
            options = listOf("Current", "Voltage (Potential difference)", "Resistance", "Heat"),
            correctIndex = 1,
            explanation = "Parallel branches ek hi 2 terminals se judi hoti hain, isliye voltage same rehta hai."
        ),
        QuizQuestion(
            id = "b2",
            track = ExamTrack.BOARDS,
            question = "Electric power ka SI unit kya hota hai?",
            options = listOf("Joule", "Volt", "Watt", "Coulomb"),
            correctIndex = 2,
            explanation = "Power = Work/Time = Joule/sec, jise Watt (W) kehte hain."
        ),
        QuizQuestion(
            id = "c1",
            track = ExamTrack.COLLEGE,
            question = "HashMap mein average key lookup ki time complexity kya hoti hai?",
            options = listOf("O(1)", "O(n)", "O(log n)", "O(n²)"),
            correctIndex = 0,
            explanation = "Good hash function ke saath HashMap average case mein O(1) lookup deta hai."
        ),
        QuizQuestion(
            id = "c2",
            track = ExamTrack.COLLEGE,
            question = "Sorted array mein target sum pair dhundhne ka best fast pattern kaun sa hai?",
            options = listOf("Bubble sort", "Two Pointers", "Nested 3 loops", "Recursion only"),
            correctIndex = 1,
            explanation = "Two Pointers left aur right se move karke O(n) time aur O(1) space mein solve kar deta hai."
        )
    )
}
