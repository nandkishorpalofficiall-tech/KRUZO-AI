package com.example

import com.example.ai.buildStudioVoiceCacheKey
import com.example.ai.humanizeForSpeech
import com.example.ai.splitIntoNaturalChunks
import com.example.data.AiProvider
import com.example.data.ChatMessage
import com.example.data.GoalItem
import com.example.data.GoalMilestone
import com.example.data.HabitItem
import com.example.data.KruzoConfig
import com.example.data.KruzoPersona
import com.example.data.OfflineSmartTools
import com.example.data.ExamDeadline
import com.example.data.ExamTrack
import com.example.data.StudyBadge
import com.example.data.StudyCurriculum
import com.example.data.StudyState
import com.example.data.KruzoOfflineBrain
import com.example.data.LIVE_SESSION_FALLBACK_REPLY
import com.example.data.OFFLINE_GREETING_REPLY
import com.example.data.OverlayStyle
import com.example.data.VoiceGender
import com.example.data.VoicePackState
import com.example.data.VoiceTone
import com.example.data.VoiceType
import com.example.data.buildOfflineVoicePackPhrases
import com.example.data.computePauseMultiplier
import com.example.data.computeWarmPitch
import com.example.data.computeWarmRate
import com.example.ui.theme.AppFontStyle
import com.example.data.buildChatExportMarkdown
import com.example.data.evaluateUnlockedBadges
import com.example.data.formatQuietHour
import com.example.data.generateReferralCode
import com.example.data.parseGoalMilestonesFromText
import com.example.data.resolvePromptTemplate
import com.example.data.todayIsoDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `active api key and model stay isolated per provider`() {
        val cfg = KruzoConfig(
            provider = AiProvider.GEMINI,
            apiKeys = mapOf(
                AiProvider.GEMINI to "gem-key",
                AiProvider.OPENAI to "sk-openai-key"
            ),
            modelNames = mapOf(
                AiProvider.GEMINI to "gemini-2.5-pro"
            )
        )
        assertEquals("gem-key", cfg.activeApiKey)
        assertEquals("gemini-2.5-pro", cfg.activeModel)
        assertTrue(cfg.hasAnyActiveKey)

        val switched = cfg.copy(provider = AiProvider.OPENAI)
        assertEquals("sk-openai-key", switched.activeApiKey)
        assertEquals(AiProvider.OPENAI.defaultModel, switched.activeModel)

        val empty = cfg.copy(provider = AiProvider.GROQ)
        assertEquals("", empty.activeApiKey)
        assertFalse(empty.hasAnyActiveKey)
    }

    @Test
    fun `resolved system prompt interpolates display name and respects custom prompt`() {
        val assistant = KruzoConfig(userName = "Alex", persona = KruzoPersona.ASSISTANT)
        assertTrue(assistant.resolvedSystemPrompt.contains("Alex"))
        assertFalse(assistant.resolvedSystemPrompt.contains("{name}"))

        val custom = KruzoConfig(
            userName = "Sam",
            persona = KruzoPersona.CUSTOM,
            customSystemPrompt = "Act as a travel guide for {name}."
        )
        assertEquals("Act as a travel guide for Sam.", custom.resolvedSystemPrompt)
    }

    @Test
    fun `markdown chat export includes metadata and turns`() {
        val cfg = KruzoConfig(
            userName = "Alex",
            provider = AiProvider.GEMINI,
            persona = KruzoPersona.CODER
        )
        val msgs = listOf(
            ChatMessage(id = "1", isUser = true, text = "Hello Kruzo", tag = "YOU", time = "9:00 AM"),
            ChatMessage(id = "2", isUser = false, text = "Hi Alex!", tag = "GEMINI", time = "9:01 AM")
        )
        val md = buildChatExportMarkdown(msgs, cfg)
        assertTrue(md.contains("# Kruzo AI Conversation"))
        assertTrue(md.contains("Coding Partner"))
        assertTrue(md.contains("Hello Kruzo"))
        assertTrue(md.contains("Hi Alex!"))
    }

    @Test
    fun `prompt template interpolation fills name and topic`() {
        val result = resolvePromptTemplate("Plan for {name}: {topic}", "Ship app v2", "Nand")
        assertEquals("Plan for Nand: Ship app v2", result)
    }

    @Test
    fun `offline smart tools convert units calculate tips and count words`() {
        val miles = OfflineSmartTools.convertUnit("10 km to miles")
        assertNotNull(miles)
        assertTrue(miles!!.contains("6.21 mi"))

        val temp = OfflineSmartTools.convertUnit("100 c to f")
        assertNotNull(temp)
        assertTrue(temp!!.contains("212 f"))

        val tip = OfflineSmartTools.calculateTip("tip on 50 at 20%")
        assertNotNull(tip)
        assertTrue(tip!!.contains("10.00"))
        assertTrue(tip.contains("60.00"))

        val words = OfflineSmartTools.countWords("count words in Kruzo helps achieve goals")
        assertEquals("4 words, 25 characters.", words)
    }

    @Test
    fun `goal milestone parser cleans bullets and computes progress`() {
        val raw = """
            1. Define scope
            - Build MVP
            * Test edge cases
        """.trimIndent()
        val parsed = parseGoalMilestonesFromText(raw)
        assertEquals(3, parsed.size)
        assertEquals("Define scope", parsed[0].title)

        val goal = GoalItem(
            title = "Launch",
            milestones = listOf(
                GoalMilestone(id = "a", title = "Step 1", isDone = true),
                GoalMilestone(id = "b", title = "Step 2", isDone = false)
            )
        )
        assertEquals(0.5f, goal.progress, 0.001f)
        assertFalse(goal.isCompleted)
        assertEquals("Step 2", goal.nextMilestone?.title)
    }

    @Test
    fun `habit streak stays alive before today ends`() {
        val daysDesc = listOf("2026-12-20", "2026-12-19", "2026-12-18", "2026-12-17")
        val habit = HabitItem(
            title = "Code daily",
            completedDates = setOf("2026-12-19", "2026-12-18")
        )
        assertEquals(2, habit.currentStreak("2026-12-20", daysDesc))
    }

    @Test
    fun `aaj ka plan daily completion counts steps accurately`() {
        val today = todayIsoDate()
        val partial = StudyState(
            lessonDoneDate = today,
            deadlinesCheckedDate = today
        )
        assertEquals(2, partial.completedStepsToday)
        assertFalse(partial.isDailyPlanCompleteToday)

        val complete = partial.copy(
            pocketCheckedDate = today,
            quizDoneDate = today
        )
        assertEquals(4, complete.completedStepsToday)
        assertTrue(complete.isDailyPlanCompleteToday)
    }

    @Test
    fun `evaluateUnlockedBadges unlocks only progress-based milestones`() {
        val empty = StudyState()
        assertTrue(evaluateUnlockedBadges(empty).isEmpty())

        val active = StudyState(
            questionsAskedCount = 100,
            streakDays = 7,
            quizzesCompletedCount = 4,
            weeklyTestsCompletedCount = 1,
            notesSharedCount = 2,
            answersSharedCount = 1,
            lastQuizScore = 5
        )
        val badges = evaluateUnlockedBadges(active)
        assertTrue(StudyBadge.PEHLA_KADAM.id in badges)
        assertTrue(StudyBadge.SAWAL_SHOOTER.id in badges)
        assertTrue(StudyBadge.STREAK_MASTER.id in badges)
        assertTrue(StudyBadge.REVISION_ROYAL.id in badges)
        assertTrue(StudyBadge.MENTOR.id in badges)
        assertTrue(StudyBadge.TOPPER_MODE.id in badges)
    }

    @Test
    fun `study curriculum provides 5 daily quiz questions and 10 weekly mock questions`() {
        ExamTrack.entries.forEach { track ->
            val daily = StudyCurriculum.dailyQuizForToday(track, "2026-12-20")
            val weekly = StudyCurriculum.weeklyTestForTrack(track)
            assertEquals(5, daily.size)
            assertEquals(10, weekly.size)
            assertEquals(daily.map { it.id }.toSet().size, 5)
            assertEquals(weekly.map { it.id }.toSet().size, 10)
        }
    }

    @Test
    fun `exam deadline days remaining referral code and quiet hour format properly`() {
        val deadline = ExamDeadline(title = "Midterm Exam", track = ExamTrack.GENERAL, targetDateIso = "2026-12-30")
        assertEquals(10, deadline.daysRemaining("2026-12-20"))

        val code = generateReferralCode("Aarav Sharma")
        assertTrue(code.startsWith("AARA"))
        assertEquals(7, code.length)

        val fallback = generateReferralCode("   ")
        assertTrue(fallback.startsWith("AAJK"))

        assertEquals("12 AM", formatQuietHour(0))
        assertEquals("7 AM", formatQuietHour(7))
        assertEquals("12 PM", formatQuietHour(12))
        assertEquals("10 PM", formatQuietHour(22))
    }

    @Test
    fun `offline brain answers everyday questions and utilities without internet`() {
        val identity = KruzoOfflineBrain.answer("Who are you?", "Nand")
        assertNotNull(identity)
        assertTrue(identity!!.contains("KRUZO AI"))

        val water = KruzoOfflineBrain.answer("how much water should I drink daily")
        assertNotNull(water)
        assertTrue(water!!.contains("litre"))

        val gst = KruzoOfflineBrain.answer("gst 18% on 1000")
        assertNotNull(gst)
        assertTrue(gst!!.contains("180"))
        assertTrue(gst.contains("1180"))

        val discount = KruzoOfflineBrain.answer("20% off 1500")
        assertNotNull(discount)
        assertTrue(discount!!.contains("300"))
        assertTrue(discount.contains("1200"))

        val bmi = KruzoOfflineBrain.answer("bmi 65 kg 170 cm")
        assertNotNull(bmi)
        assertTrue(bmi!!.contains("22.5"))

        val newton = KruzoOfflineBrain.answer("explain newton laws")
        assertNotNull(newton)
        assertTrue(newton!!.contains("F = ma"))
    }

    @Test
    fun `voice gender overlay styles and font styles expose expected options`() {
        assertEquals(2, VoiceGender.entries.size)
        assertEquals("Fola", VoiceGender.FEMALE.defaultGeminiVoice)
        assertEquals("Bodi", VoiceGender.MALE.defaultGeminiVoice)

        assertEquals(listOf("Orb", "Pet", "Name"), OverlayStyle.entries.map { it.shortLabel })
        assertTrue(AppFontStyle.entries.size >= 4)
    }

    @Test
    fun `custom overlay name falls back to userName and supports independent spot styles`() {
        val defaultCfg = KruzoConfig(userName = "Nand", overlayCustomName = "")
        assertEquals("Nand", defaultCfg.displayOverlayName)

        val customCfg = KruzoConfig(
            userName = "Nand",
            overlayCustomName = "  KruzoBuddy1234567890  ",
            homeCompanionStyle = OverlayStyle.PET,
            bottomBarStyle = OverlayStyle.ORB,
            overlayStyle = OverlayStyle.NAME
        )
        assertEquals("KruzoBuddy123456", customCfg.displayOverlayName)
        assertEquals(16, customCfg.displayOverlayName.length)
        assertEquals(OverlayStyle.PET, customCfg.homeCompanionStyle)
        assertEquals(OverlayStyle.ORB, customCfg.bottomBarStyle)
        assertEquals(OverlayStyle.NAME, customCfg.overlayStyle)
    }

    @Test
    fun `humanizeForSpeech strips emojis markdown and formats symbols naturally`() {
        val raw = "**Great job!** ✅ You saved ₹1,200 (20%) • 25-min lesson → Done! https://example.com"
        val spoken = humanizeForSpeech(raw)
        assertTrue(!spoken.contains("*"))
        assertTrue(!spoken.contains("https://"))
        assertTrue(!spoken.contains("✅"))
        assertTrue(spoken.contains("1,200 rupees"))
        assertTrue(spoken.contains("20 percent"))
        assertTrue(spoken.contains("25 minute"))

        val chunks = splitIntoNaturalChunks("Namaste! Aaj ka plan start karein? Main bilkul ready hoon.")
        assertTrue(chunks.size >= 2)
        assertTrue(chunks.any { it.endsWith("?") })
    }

    @Test
    fun `buildStudioVoiceCacheKey is deterministic case-insensitive and separates voices`() {
        val fola1 = buildStudioVoiceCacheKey("Fola", "Namaste! Ready to study?")
        val fola2 = buildStudioVoiceCacheKey("fola", "  namaste! ready to study?  ")
        val bodi = buildStudioVoiceCacheKey("Bodi", "Namaste! Ready to study?")

        assertEquals(fola1, fola2)
        assertTrue(fola1 != bodi)
        assertEquals(32, fola1.length)
        assertTrue(fola1.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun `phone call speech humanizer strips bullets links symbols and adds contractions`() {
        val raw = """
            - I am ready to help! Do not worry about it.
            1. Check [today's plan](https://example.com/plan)
            * It is super quick (just 5 minutes) ✅
        """.trimIndent()
        val spoken = humanizeForSpeech(raw)
        assertTrue(spoken.contains("I'm ready"))
        assertTrue(spoken.contains("Don't worry"))
        assertTrue(spoken.contains("It's super quick"))
        assertTrue(spoken.contains("today's plan"))
        assertFalse(spoken.contains("https://"))
        assertFalse(spoken.contains("["))
        assertFalse(spoken.contains("]"))
        assertFalse(spoken.contains("*"))
        assertFalse(spoken.contains("("))
        assertFalse(spoken.contains("✅"))

        val longSentence = "First take a quick breath, then open your notes for today, and after that we can finish the five question quiz together."
        val chunks = splitIntoNaturalChunks(longSentence)
        assertTrue(chunks.size >= 2)

        val cfg = KruzoConfig(userName = "Nand", persona = KruzoPersona.CODER)
        assertTrue(cfg.resolvedVoiceSystemPrompt.contains("phone call"))
        assertTrue(cfg.resolvedVoiceSystemPrompt.contains("Never read out markdown"))
    }

    @Test
    fun `voice types warmth pitch and style calibration stay natural`() {
        val femaleVoices = VoiceType.forGender(VoiceGender.FEMALE)
        val maleVoices = VoiceType.forGender(VoiceGender.MALE)
        assertTrue(femaleVoices.size >= 3)
        assertTrue(maleVoices.size >= 4)
        assertEquals(VoiceType.CHARON, VoiceType.fromGeminiName("charon", VoiceGender.MALE))
        assertEquals(VoiceType.FOLA, VoiceType.fromGeminiName("unknown", VoiceGender.FEMALE))

        val brightPitch = computeWarmPitch(1.0f, 0.0f, VoiceGender.FEMALE, VoiceType.FOLA, VoiceTone.PHONE_CALL, true)
        val warmPitch = computeWarmPitch(1.0f, 1.0f, VoiceGender.FEMALE, VoiceType.FOLA, VoiceTone.WARM, true)
        assertTrue(warmPitch < brightPitch)

        val extremeHigh = computeWarmPitch(1.9f, 0.0f, VoiceGender.FEMALE, VoiceType.PUCK, VoiceTone.LIVELY, true)
        val extremeLow = computeWarmPitch(0.3f, 1.0f, VoiceGender.MALE, VoiceType.CHARON, VoiceTone.CALM, true)
        assertTrue(extremeHigh <= 1.12f)
        assertTrue(extremeLow >= 0.86f)

        val calmRate = computeWarmRate(1.0f, 0.85f, VoiceType.KORE, VoiceTone.CALM)
        val livelyRate = computeWarmRate(1.0f, 0.25f, VoiceType.PUCK, VoiceTone.LIVELY)
        assertTrue(calmRate < livelyRate)

        assertTrue(computePauseMultiplier(0.9f, VoiceTone.CALM) > computePauseMultiplier(0.2f, VoiceTone.LIVELY))

        val warmKey = buildStudioVoiceCacheKey("Fola", "Hi there", "warm_w8")
        val livelyKey = buildStudioVoiceCacheKey("Fola", "Hi there", "lively_w2")
        assertTrue(warmKey != livelyKey)
    }

    @Test
    fun `offline voice pack includes fallback live session line and tracks progress`() {
        val phrases = buildOfflineVoicePackPhrases("Nand", "Fola", VoiceTone.PHONE_CALL)
        assertTrue(phrases.size >= 15)
        assertEquals(phrases.size, phrases.distinct().size)
        assertTrue(phrases.all { it.isNotBlank() })
        assertTrue(LIVE_SESSION_FALLBACK_REPLY in phrases)
        assertTrue(OFFLINE_GREETING_REPLY in phrases)
        assertTrue(LIVE_SESSION_FALLBACK_REPLY.contains("live session", ignoreCase = true))

        val half = VoicePackState(isDownloading = true, cachedCount = 9, totalCount = 18)
        assertEquals(0.5f, half.progress, 0.001f)
        assertFalse(half.isComplete)

        val done = VoicePackState(isDownloading = false, cachedCount = 18, totalCount = 18)
        assertEquals(1.0f, done.progress, 0.001f)
        assertTrue(done.isComplete)
    }
}
