package com.example.data

import java.util.UUID

// --- Persistent Language Copy (English | Hinglish | Hindi) ---

data class IndiaLocalizedCopy(
    val greetingPrefix: String,
    val subtitleIdle: String,
    val subtitleListening: String,
    val subtitleThinking: String,
    val subtitleSpeaking: String,
    val askPlaceholder: String,
    val quickLaunchTitle: String,
    val usageTitle: String,
    val upgradeLabel: String,
    val freeBetaBadge: String,
    val exploreTitle: String,
    val chatEmptyTitle: String,
    val chatEmptySubtitle: String,
    val chatPlaceholder: String,
    val starterPrompts: List<String>,
    val quickChips: List<Pair<String, String>> // label to prompt
)

fun localizedCopy(language: StudyLanguage): IndiaLocalizedCopy = when (language) {
    StudyLanguage.ENGLISH -> IndiaLocalizedCopy(
        greetingPrefix = "Hello",
        subtitleIdle = "What would you like to learn or solve today?",
        subtitleListening = "Listening...",
        subtitleThinking = "Thinking...",
        subtitleSpeaking = "Speaking • Tap to stop",
        askPlaceholder = "Ask anything (offline or online)...",
        quickLaunchTitle = "India Quick-Launch",
        usageTitle = "Daily Free Limits",
        upgradeLabel = "Pro • ₹5/day",
        freeBetaBadge = "Free Beta — All Unlocked",
        exploreTitle = "Explore",
        chatEmptyTitle = "Start a conversation",
        chatEmptySubtitle = "Switch language or persona above, attach a photo doubt, or pick a prompt.",
        chatPlaceholder = "Ask any question...",
        starterPrompts = listOf(
            "Explain Ohm's Law for a 5-mark exam answer",
            "Give me a 100g vegetarian Indian protein day plan",
            "Write a 30s 9:16 Reel script on discipline",
            "Ask me 3 rapid-fire lab viva & HR questions"
        ),
        quickChips = listOf(
            "Daily brief" to "Daily brief",
            "Newton laws" to "Newton laws",
            "GST 18% on 1000" to "GST 18% on 1000",
            "Tell a joke" to "Tell me a joke"
        )
    )
    StudyLanguage.HINGLISH -> IndiaLocalizedCopy(
        greetingPrefix = "Namaste",
        subtitleIdle = "Aaj kya seekhna ya solve karna hai?",
        subtitleListening = "Sun raha hoon...",
        subtitleThinking = "Soch raha hoon...",
        subtitleSpeaking = "Bol raha hoon • Rokne ke liye tap karo",
        askPlaceholder = "Pucho kuch bhi (offline ya online)...",
        quickLaunchTitle = "India Quick-Launch",
        usageTitle = "Aaj ki Free Limits",
        upgradeLabel = "Pro • ₹5/day",
        freeBetaBadge = "Free Beta — All Unlocked",
        exploreTitle = "Explore",
        chatEmptyTitle = "Baat shuru karo",
        chatEmptySubtitle = "Upar language ya persona badlo, photo doubt bhejo, ya quick sawal chuno.",
        chatPlaceholder = "Pucho koi bhi sawal...",
        starterPrompts = listOf(
            "Ohm's Law ko 5-mark exam format mein Hinglish mein samjhao",
            "₹150 budget mein 100g veg Indian protein plan banao",
            "Discipline par 30s 9:16 Reel script likho",
            "Lab viva aur interview ke 3 rapid-fire sawal pucho"
        ),
        quickChips = listOf(
            "Daily brief" to "Daily brief",
            "Newton laws" to "Newton laws",
            "GST 18% on 1000" to "GST 18% on 1000",
            "Ek joke" to "Tell me a joke"
        )
    )
    StudyLanguage.HINDI -> IndiaLocalizedCopy(
        greetingPrefix = "नमस्ते",
        subtitleIdle = "आज क्या सीखना या हल करना है?",
        subtitleListening = "सुन रहा हूँ...",
        subtitleThinking = "सोच रहा हूँ...",
        subtitleSpeaking = "बोल रहा हूँ • रोकने के लिए टैप करें",
        askPlaceholder = "कुछ भी पूछें (ऑफलाइन या ऑनलाइन)...",
        quickLaunchTitle = "इंडिया क्विक-लॉन्च",
        usageTitle = "आज की फ्री लिमिट",
        upgradeLabel = "प्रो • ₹5/दिन",
        freeBetaBadge = "फ्री बीटा — सब अनलॉक",
        exploreTitle = "एक्सप्लोर करें",
        chatEmptyTitle = "बातचीत शुरू करें",
        chatEmptySubtitle = "ऊपर भाषा या मोड चुनें, फोटो डाउट जोड़ें या कोई सवाल चुनें।",
        chatPlaceholder = "कोई भी सवाल पूछें...",
        starterPrompts = listOf(
            "ओम का नियम 5 अंक के परीक्षा उत्तर में समझाइए",
            "₹150 बजट में 100g शाकाहारी भारतीय प्रोटीन डाइट प्लान दें",
            "अनुशासन पर 30 सेकंड की 9:16 रील स्क्रिप्ट लिखें",
            "प्रैक्टिकल वाइवा और इंटरव्यू के 3 त्वरित प्रश्न पूछें"
        ),
        quickChips = listOf(
            "दैनिक ब्रीफ" to "Daily brief",
            "न्यूटन के नियम" to "Newton laws",
            "GST 18% ₹1000" to "GST 18% on 1000",
            "एक चुटकुला" to "Tell me a joke"
        )
    )
}

// --- Free Daily Usage Limits ---

const val DAILY_FREE_VOICE_MINUTES = 10
const val DAILY_FREE_EXPORTS = 3

// --- Indian Diet & Protein Tracker ---

data class IndianFoodItem(
    val id: String,
    val name: String,
    val category: String,
    val servingLabel: String,
    val proteinGrams: Int,
    val approxCostInr: Int,
    val calories: Int,
    val isMessFriendly: Boolean = true
)

data class ProteinLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val foodName: String,
    val servingLabel: String,
    val proteinGrams: Int,
    val costInr: Int,
    val dateIso: String = todayIsoDate(),
    val timeLabel: String = ""
)

val COMMON_INDIAN_FOODS: List<IndianFoodItem> = listOf(
    IndianFoodItem("soy", "Soy Chunks (Boiled)", "Veg • Mess", "50g dry", 26, 12, 173, true),
    IndianFoodItem("whey", "Whey Protein", "Supplement", "1 scoop (30g)", 24, 65, 120, false),
    IndianFoodItem("paneer", "Paneer Cubes / Bhurji", "Veg • Dairy", "100g", 18, 38, 265, true),
    IndianFoodItem("eggs4", "Boiled Eggs (4)", "Eggetarian", "4 eggs", 24, 28, 310, true),
    IndianFoodItem("eggs2", "Boiled Eggs (2)", "Eggetarian", "2 eggs", 12, 14, 155, true),
    IndianFoodItem("chicken", "Chicken Breast / Curry", "Non-Veg", "100g", 27, 45, 165, false),
    IndianFoodItem("dal", "Toor / Moong Dal", "Mess Staple", "1 katori", 7, 12, 120, true),
    IndianFoodItem("rajma", "Rajma / Chole", "Mess Staple", "1 katori", 9, 18, 175, true),
    IndianFoodItem("roti2", "Wheat Roti / Chapati", "Mess Staple", "2 rotis", 6, 8, 210, true),
    IndianFoodItem("curd", "Curd / Dahi", "Veg • Dairy", "1 katori (150g)", 5, 12, 95, true),
    IndianFoodItem("sattu", "Chana Sattu Drink", "Budget Boost", "50g", 10, 10, 205, true),
    IndianFoodItem("chana", "Roasted Chana", "Hostel Snack", "50g", 10, 10, 180, true),
    IndianFoodItem("sprouts", "Moong Sprouts", "Veg • Hostel", "1 bowl", 8, 15, 110, true),
    IndianFoodItem("milk", "Toned Milk", "Veg • Dairy", "1 glass (250ml)", 8, 18, 150, true)
)

// --- Exam & Viva Prep (Diploma / Engineering / Lab & HR Viva) ---

enum class VivaPrepMode(val label: String, val badge: String) {
    DIPLOMA("Diploma", "MSBTE / Poly"),
    ENGINEERING("Engineering", "B.Tech / Sem"),
    INTERVIEW("Placements", "Lab & HR Viva")
}

data class VivaQuestion(
    val id: String,
    val mode: VivaPrepMode,
    val subject: String,
    val question: String,
    val shortAnswer: String,
    val markTip: String
)

val VIVA_QUESTION_BANK: List<VivaQuestion> = listOf(
    VivaQuestion(
        "d1", VivaPrepMode.DIPLOMA, "Electrical / Circuits",
        "State Ohm's Law and mention one limitation.",
        "At constant temperature, current (I) through a conductor is directly proportional to potential difference (V): V = IR. Limitation: does not hold for non-linear devices like diodes or transistors.",
        "Write formula + SI unit (Ohm, Ω) + 1 limitation for full 2 marks."
    ),
    VivaQuestion(
        "d2", VivaPrepMode.DIPLOMA, "Workshop / Mechanical",
        "What is the difference between Welding and Brazing?",
        "Welding melts the base metals to fuse them together (high temp). Brazing joins metals using a filler metal melted above 450°C without melting the base metals.",
        "Put differences in a 2-column table (Temp, Base Metal, Strength) for 4 marks."
    ),
    VivaQuestion(
        "d3", VivaPrepMode.DIPLOMA, "Programming / DBMS",
        "Why do we use Normalization in DBMS?",
        "Normalization removes duplicate data (redundancy) and prevents insert, update, and delete anomalies by organizing tables into 1NF, 2NF, 3NF.",
        "Give one tiny example table splitting into 2 tables to score 6/6."
    ),
    VivaQuestion(
        "e1", VivaPrepMode.ENGINEERING, "OS & Architecture",
        "Explain Deadlock and list the 4 Coffman conditions.",
        "Deadlock is a state where processes wait forever for resources held by each other. Conditions: Mutual Exclusion, Hold and Wait, No Preemption, Circular Wait.",
        "Name all 4 conditions + 1 prevention method for a 5-mark answer."
    ),
    VivaQuestion(
        "e2", VivaPrepMode.ENGINEERING, "DSA",
        "When would you choose BFS over DFS?",
        "Use BFS to find the shortest path in an unweighted graph or level-order traversal. Use DFS for topological sort, cycle detection, and lower-memory deep searches.",
        "Mention time complexity O(V + E) for both."
    ),
    VivaQuestion(
        "e3", VivaPrepMode.ENGINEERING, "Computer Networks",
        "Differentiate between TCP and UDP.",
        "TCP is connection-oriented, reliable, and ordered (HTTP, SSH). UDP is connectionless, faster, with no delivery guarantee (live video, DNS, gaming).",
        "Draw the 3-way handshake (SYN, SYN-ACK, ACK) to impress examiners."
    ),
    VivaQuestion(
        "p1", VivaPrepMode.INTERVIEW, "HR & Self-Intro",
        "How do you answer 'Tell me about yourself' in 60 seconds?",
        "Use Present–Past–Future: your current course/branch, one real project or practical skill you built, and the role you are excited to grow into.",
        "Keep it crisp under 60 seconds and end with a smile and confident eye contact."
    ),
    VivaQuestion(
        "p2", VivaPrepMode.INTERVIEW, "Lab Practical Viva",
        "What is the difference between Verification and Validation?",
        "Verification checks if we are building the product right (reviews, specs, docs). Validation checks if we are building the right product (testing real user flows).",
        "Memorize: Verification = process/docs; Validation = working software."
    ),
    VivaQuestion(
        "p3", VivaPrepMode.INTERVIEW, "Project Viva",
        "How do you handle a viva question when you don't know the exact answer?",
        "Stay calm, state honestly what you do know about the related concept, explain how you would test or look it up, and never bluff wrong formulas.",
        "Examiners reward honest reasoning and clear fundamentals far more than guessing."
    )
)

fun buildExamSolverPrompt(
    mode: VivaPrepMode,
    subject: String,
    topic: String,
    marks: Int,
    language: StudyLanguage
): String {
    val langRule = when (language) {
        StudyLanguage.HINGLISH -> "Reply in clear Hinglish (Hindi in English letters)."
        StudyLanguage.HINDI -> "Reply in clear, exam-ready Hindi."
        StudyLanguage.ENGLISH -> "Reply in crisp Indian English."
    }
    return "Act as an expert ${mode.label} (${mode.badge}) examiner for $subject. " +
        "Solve this topic for a $marks-mark exam question: \"$topic\". " +
        "Include: (1) Direct definition/opening, (2) Step-by-step marks breakdown totaling $marks marks, " +
        "(3) Diagram/formula hint if relevant, and (4) 2 quick viva follow-up questions with short answers. $langRule"
}

// --- 9:16 Reel Script Engine ---

enum class ReelScriptStyle(val label: String, val tag: String) {
    STORYBOOK("Storybook", "Visual Tale"),
    MORAL("Moral", "Life Lesson"),
    CREATOR("Creator", "Tech / Tips"),
    STUDENT("Student", "Hostel / Exam")
}

data class GeneratedReelScript(
    val hook: String,
    val scenes: List<Pair<String, String>>, // timestamp to visual/VO
    val caption: String,
    val hashtags: String
) {
    fun asExportText(): String = buildString {
        appendLine("9:16 REEL SCRIPT")
        appendLine("HOOK (0-3s): $hook")
        appendLine()
        scenes.forEach { (time, line) ->
            appendLine("[$time] $line")
        }
        appendLine()
        appendLine("CAPTION: $caption")
        appendLine(hashtags)
    }
}

fun generateInstantReelScript(
    style: ReelScriptStyle,
    topic: String,
    language: StudyLanguage
): GeneratedReelScript {
    val cleanTopic = topic.trim().ifBlank {
        when (style) {
            ReelScriptStyle.STORYBOOK -> "A village boy who fixed a solar lantern"
            ReelScriptStyle.MORAL -> "Patience beats shortcuts"
            ReelScriptStyle.CREATOR -> "3 free study apps that save 2 hours daily"
            ReelScriptStyle.STUDENT -> "Late-night exam revision hack"
        }
    }
    return when (language) {
        StudyLanguage.HINDI -> GeneratedReelScript(
            hook = "रुकिए! '$cleanTopic' के बारे में 90% लोग यह एक बड़ी बात मिस कर देते हैं।",
            scenes = listOf(
                "0–3s" to "क्लोज़-अप शॉट + बोल्ड टेक्स्ट: '$cleanTopic' का सच 30 सेकंड में।",
                "3–12s" to "समस्या दिखाएँ — आम छात्र या क्रिएटर यहाँ रोज़ समय खो देते हैं।",
                "12–22s" to "3 तेज़ पॉइंट्स / कहानी का टर्निंग पॉइंट — साफ़ विज़ुअल कट्स के साथ।",
                "22–30s" to "CTA: इसे सेव करें और अपने एक दोस्त को शेयर करें जिसे इसकी ज़रूरत है!"
            ),
            caption = "$cleanTopic — आज ही आज़माएँ और फ़र्क़ देखें। कमेंट में बताएं अगला टॉपिक क्या हो!",
            hashtags = "#KruzoAI #IndiaCreators #ReelsIndia #${style.label}"
        )
        StudyLanguage.ENGLISH -> GeneratedReelScript(
            hook = "Stop scrolling! Almost everyone gets '$cleanTopic' wrong in the first 5 minutes.",
            scenes = listOf(
                "0–3s" to "Tight portrait frame + kinetic text: '$cleanTopic' in 30 seconds.",
                "3–12s" to "Relatable Indian setup — show the exact mistake or conflict quickly.",
                "12–22s" to "Core payoff: 3 crisp beats or the turning point of the ${style.label.lowercase()} story.",
                "22–30s" to "Strong closing frame + CTA: Save this and send it to a friend who needs it today!"
            ),
            caption = "$cleanTopic — save this 9:16 breakdown for later. Comment 'PART 2' if you want more!",
            hashtags = "#KruzoAI #IndiaCreators #ReelsIndia #${style.label}"
        )
        StudyLanguage.HINGLISH -> GeneratedReelScript(
            hook = "Ruko! '$cleanTopic' ke baare mein 90% log ye ek baat miss kar dete hain.",
            scenes = listOf(
                "0–3s" to "Tight 9:16 frame + bold yellow/cyan caption: '$cleanTopic' — 30 sec mein clear!",
                "3–12s" to "Relatable scene — hostel/desk ya everyday India moment se tension build karo.",
                "12–22s" to "Main twist / 3 rapid steps: har 2.5 sec mein quick jump-cut rakho for retention.",
                "22–30s" to "End frame CTA: Isse abhi Save karo aur apne dost ko DM karo jo ye face kar raha hai!"
            ),
            caption = "$cleanTopic — short, practical aur Indian audience ke liye ready. Agla topic comment karo!",
            hashtags = "#KruzoAI #HinglishCreator #ReelsIndia #${style.label}"
        )
    }
}

// --- INR Pricing Plans (UI Preview Only — No Real Payment Keys) ---

data class PricingPlan(
    val id: String,
    val title: String,
    val priceDisplay: String,
    val cadenceLabel: String,
    val badge: String?,
    val perUnitNote: String,
    val features: List<String>,
    val isHighlighted: Boolean = false
)

val INR_PRICING_PLANS: List<PricingPlan> = listOf(
    PricingPlan(
        id = "free_tier",
        title = "Free Access",
        priceDisplay = "₹0",
        cadenceLabel = "forever",
        badge = "INCLUDED",
        perUnitNote = "Start free with daily limits • No card needed",
        features = listOf(
            "10 min/day AI voice (Cloud + Indian TTS)",
            "3/day AI script & chat exports",
            "Full offline Q&A & Indian protein tracker",
            "Starter Diploma, Engineering & Viva cards"
        )
    ),
    PricingPlan(
        id = "daily_pass",
        title = "Daily Pass",
        priceDisplay = "₹5",
        cadenceLabel = "/ day",
        badge = "POCKET FRIENDLY",
        perUnitNote = "Just ₹5 for 24 hours • Ideal for exam crunch",
        features = listOf(
            "Unlimited AI voice minutes for the day",
            "Unlimited Exam, Viva & 9:16 Script exports",
            "Full Diploma, Engineering & Placement banks",
            "More pro features available soon!"
        )
    ),
    PricingPlan(
        id = "weekly_pass",
        title = "Weekly Pass",
        priceDisplay = "₹30",
        cadenceLabel = "/ week",
        badge = "BEST VALUE",
        perUnitNote = "Only ₹4.28/day • Save ₹5 vs daily pass",
        features = listOf(
            "Everything in Daily Pass for 7 full days",
            "Priority AI response & voice speed",
            "Unlimited 9:16 Reel scripts, hooks & captions",
            "Early access to new features coming soon!"
        ),
        isHighlighted = true
    )
)
