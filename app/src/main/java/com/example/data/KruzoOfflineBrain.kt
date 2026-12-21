package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.pow

/**
 * Built-in on-device knowledge base and everyday utility solver for KRUZO AI.
 * Answers normal day-to-day questions instantly with zero internet and zero API key.
 */
object KruzoOfflineBrain {

    private data class QaEntry(
        val keywords: List<String>,
        val reply: String,
        val minMatches: Int = 1
    )

    private val entries: List<QaEntry> = listOf(
        // Identity & KRUZO AI
        QaEntry(
            listOf("who are you", "what is your name", "your name", "kaun ho", "tum kaun", "apna naam", "introduce"),
            "Main **KRUZO AI** hoon — aapka cute pet study & daily companion! Main bina internet ke bhi day-to-day sawal, formulas, conversions, notes, alarm aur motivation de sakta hoon."
        ),
        QaEntry(
            listOf("what can you do", "help", "features", "kya kar sakte", "commands"),
            "Bina internet ke main ye sab kar sakta hoon:\n• Day-to-day GK, science, formulas & coding basics\n• GST, discount, EMI, BMI, simple interest & unit convert\n• Notes save/read, alarms, timers, torch & daily brief\n• Jokes, motivation, study hacks & Hindi-English phrases\n• API key lagane par live cloud AI & photo doubt-solver!"
        ),
        QaEntry(
            listOf("good morning", "subah", "suprabhat", "gm"),
            "Good morning! Ek glass paani piyo, 2 deep breaths lo, aur aaj ka sabse important 1 goal pehle complete karo. KRUZO AI aapke saath hai!"
        ),
        QaEntry(
            listOf("good afternoon", "afternoon"),
            "Good afternoon! Thoda stretch kar lo aur agar thak gaye ho toh 5-minute ka break lekar wapas focus karo."
        ),
        QaEntry(
            listOf("good evening", "shaam"),
            "Good evening! Aaj ka review karte hain — kya sabse accha raha aur kaunsa ek kaam kal ke liye bacha hai?"
        ),
        QaEntry(
            listOf("good night", "shubh ratri", "gn", "going to sleep", "sone ja raha"),
            "Good night! Phone side rakh do, 7–8 ghante ki achhi neend lo. Kal fresh mind ke saath milte hain!"
        ),
        QaEntry(
            listOf("how are you", "kaise ho", "kya haal", "what's up", "whats up"),
            "Main bilkul mast aur charged hoon! Aap batao — aaj kya seekhna ya solve karna hai?"
        ),
        QaEntry(
            listOf("thank you", "thanks", "shukriya", "dhanyawad", "thx"),
            "Always welcome! Kabhi bhi madad chahiye ho toh KRUZO AI yahin hai."
        ),
        QaEntry(
            listOf("bye", "see you", "alvida", "goodbye"),
            "Bye! Take care and keep glowing. Jab zaroorat ho bas tap kar dena!"
        ),
        QaEntry(
            listOf("love you", "cute", "good boy", "good pet", "pyara"),
            "Aww thank you! Mera star chamak gaya! Chalo milkar aaj ka target crush karte hain."
        ),

        // Health & Daily Life
        QaEntry(
            listOf("how much water", "drink water", "hydration", "paani kitna", "pani kitna"),
            "Ek healthy adult/student ko roz lagbhag **2.5 se 3 litre (8–10 glass)** paani peena chahiye. Garmi ya workout mein thoda aur zyada!"
        ),
        QaEntry(
            listOf("how much sleep", "sleep hours", "neend kitni", "sleep tip", "can't sleep", "insomnia"),
            "Teenagers aur students ko roz **7–9 ghante** ki sleep chahiye. Sone se 45 min pehle phone screen kam karo aur room thanda-andhera rakho."
        ),
        QaEntry(
            listOf("headache", "sar dard", "sir dard"),
            "Screen break lo, 1–2 glass paani piyo, aankhein band karke 10 min rest karo aur gardan stretch karo. Agar dard tez ya baar-baar ho, toh doctor ko zaroor dikhana."
        ),
        QaEntry(
            listOf("eye strain", "eyes hurt", "aankh", "20-20-20", "screen fatigue"),
            "**20-20-20 rule** follow karo: har 20 minute baad, 20 feet door kisi cheez ko 20 second tak dekho. Blink karna mat bhoolo!"
        ),
        QaEntry(
            listOf("stress", "anxiety", "tension", "exam fear", "nervous", "ghabrahat"),
            "Deep breath try karo (**Box Breathing**): 4 sec inhale → 4 sec hold → 4 sec exhale → 4 sec hold. 4 rounds mein mind calm hota hai. Ek baar mein sirf ek chhota step lo!"
        ),
        QaEntry(
            listOf("cold", "cough", "khansi", "sardi", "zukaam"),
            "Garam paani, adrak-tulsi chai aur proper rest helpful hote hain. Steam lena bhi relief deta hai. Agar fever ya saans lene mein dikkat ho toh doctor se milo."
        ),
        QaEntry(
            listOf("healthy breakfast", "morning food", "nashta", "energy food"),
            "Fast brain energy ke liye try karo: oats + banana, poha + peanuts, eggs + toast, sprout chaat, ya besan chilla. Sugar crash se bachne ke liye protein zaroor rakho."
        ),
        QaEntry(
            listOf("posture", "back pain", "kamar dard", "sitting"),
            "Har 40 min baad khade hokar 1–2 min stretch karo. Screen eye-level par rakho, shoulders relaxed aur feet flat zameen par rakho."
        ),
        QaEntry(
            listOf("exercise", "workout", "fitness", "daily walk", "steps"),
            "Roz **30 min brisk walk** ya simple bodyweight workout (push-ups, squats, plank, stretching) se mood, focus aur memory sab boost hota hai."
        ),

        // Study Hacks & Productivity
        QaEntry(
            listOf("pomodoro", "focus timer", "padhai kaise", "how to study", "study tip", "concentrate"),
            "Best study loop:\n1. **25 min** pure focus (phone silent)\n2. **5 min** walk / water break\n3. Book band karke 3 points khud likho (**Active Recall**)\n4. 4 rounds ke baad 20 min long break."
        ),
        QaEntry(
            listOf("active recall", "yaad kaise", "memorize", "memory tip", "forget"),
            "Sirf baar-baar reading karne se yaad nahi rehta. **Active Recall** use karo: page band karke sawal khud se pucho. Phir **Spaced Repetition** (Day 1, 3, 7, 21) mein revise karo!"
        ),
        QaEntry(
            listOf("feynman", "understand hard", "samajh nahi"),
            "**Feynman Technique**: topic ko aise simple Hinglish mein samjhao jaise kisi 10 saal ke bachhe ko bata rahe ho. Jahan atak jao, bas wahi hissa dobara padho!"
        ),
        QaEntry(
            listOf("procrastination", "lazy", "mann nahi", "alas", "start study"),
            "**2-Minute Rule** lagao: khud se kaho 'bas 2 minute ke liye book kholunga / 1 question dekhunga.' Shuruat hote hi momentum ban jata hai!"
        ),
        QaEntry(
            listOf("80/20", "pareto", "smart work"),
            "**80/20 Rule**: lagbhag 80% marks/results sirf 20% high-weightage topics se aate hain. Pehle PYQs aur core chapters master karo."
        ),
        QaEntry(
            listOf("morning routine", "subah routine", "habit"),
            "Simple power routine (20 min):\n• Drink water & sunlight\n• Make bed\n• Write top 3 priorities for today\n• Finish the hardest task first ('Eat the Frog')."
        ),
        QaEntry(
            listOf("study tip", "exam tip", "neet tip", "upsc tip", "board exam", "exam preparation"),
            "Winning exam formula:\n• NCERT / core notes first\n• Daily 5–10 timed questions\n• Mistake notebook maintain karo\n• Har Sunday 1 mock test + analysis."
        ),

        // Science & Math Core Formulas
        QaEntry(
            listOf("newton", "laws of motion", "first law", "second law", "third law"),
            "Newton ke 3 Laws:\n1. **Inertia**: jab tak external force na lage, state same rehti hai.\n2. **F = ma**: force = mass × acceleration.\n3. **Action-Reaction**: har action ka equal aur opposite reaction hota hai."
        ),
        QaEntry(
            listOf("ohm", "ohms law", "v=ir", "resistance formula"),
            "**Ohm's Law**: V = I × R (Voltage = Current × Resistance). SI units: V in Volts, I in Amperes, R in Ohms (Ω). Power P = VI = I²R = V²/R."
        ),
        QaEntry(
            listOf("pythagoras", "hypotenuse", "right triangle"),
            "**Pythagoras Theorem**: a² + b² = c², jahan c hypotenuse (sabse lambi side) hai. Common triplets: (3,4,5), (5,12,13), (8,15,17)."
        ),
        QaEntry(
            listOf("quadratic", "roots formula", "discriminant"),
            "ax² + bx + c = 0 ke roots: **x = (-b ± √(b² - 4ac)) / 2a**. Sum of roots = -b/a, Product = c/a."
        ),
        QaEntry(
            listOf("circle area", "circumference", "area of circle"),
            "Circle:\n• Area = **πr²**\n• Circumference = **2πr**\n• Diameter = 2r (π ≈ 3.1416 ya 22/7)."
        ),
        QaEntry(
            listOf("speed of light", "light speed", "c value"),
            "Vacuum mein speed of light lagbhag **3 × 10⁸ m/s** (3,00,000 km per second) hoti hai."
        ),
        QaEntry(
            listOf("boiling point", "freezing point", "water boil"),
            "Normal pressure par paani ka **boiling point 100°C (212°F)** aur **freezing point 0°C (32°F)** hota hai."
        ),
        QaEntry(
            listOf("photosynthesis", "plants make food"),
            "**Photosynthesis**: Plants sunlight, chlorophyll, CO₂ aur paani (H₂O) se glucose aur oxygen banate hain.\n6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂."
        ),
        QaEntry(
            listOf("periodic table", "atomic number", "hydrogen", "carbon", "oxygen"),
            "Quick elements cheat-sheet:\nH (1), He (2), C (6), N (7), O (8), Na (11), Mg (12), Al (13), Cl (17), K (19), Ca (20), Fe (26), Cu (29), Ag (47), Au (79)."
        ),
        QaEntry(
            listOf("gravity", "value of g", "acceleration due to gravity"),
            "Earth par gravity acceleration **g ≈ 9.8 m/s²** hota hai. Weight W = m × g."
        ),

        // Indian GK & World Basics
        QaEntry(
            listOf("capital of india", "india capital", "bharat ki rajdhani"),
            "India ki capital **New Delhi** hai."
        ),
        QaEntry(
            listOf("states in india", "how many states", "union territories", "kitne rajya"),
            "India mein **28 States** aur **8 Union Territories** hain."
        ),
        QaEntry(
            listOf("national bird", "national animal", "national flower", "national anthem", "national symbols"),
            "India ke national symbols:\n• Animal: Royal Bengal Tiger\n• Bird: Indian Peacock\n• Flower: Lotus\n• Anthem: Jana Gana Mana (Rabindranath Tagore)\n• Song: Vande Mataram."
        ),
        QaEntry(
            listOf("planets", "solar system", "grah", "largest planet"),
            "Solar system mein 8 planets hain (Sun se order): **Mercury, Venus, Earth, Mars, Jupiter, Saturn, Uranus, Neptune**. Sabse bada: **Jupiter**!"
        ),
        QaEntry(
            listOf("continents", "mahadeep", "how many oceans"),
            "World mein **7 Continents** (Asia, Africa, North America, South America, Antarctica, Europe, Australia) aur **5 Oceans** (Pacific, Atlantic, Indian, Southern, Arctic) hain."
        ),
        QaEntry(
            listOf("largest country", "smallest country", "tallest mountain", "everest", "longest river"),
            "World quick facts:\n• Tallest mountain: **Mt. Everest** (8,849 m)\n• Largest ocean: **Pacific**\n• Largest country by area: **Russia**\n• Highest population: **India**."
        ),
        QaEntry(
            listOf("full form of cpu", "cpu full form", "ram full form", "url full form", "http", "html", "pdf"),
            "Common full forms:\n• CPU: Central Processing Unit\n• RAM: Random Access Memory\n• URL: Uniform Resource Locator\n• HTML: HyperText Markup Language\n• PDF: Portable Document Format\n• UPI: Unified Payments Interface."
        ),
        QaEntry(
            listOf("upi full form", "aadhaar", "pan card", "ifsc", "gst full form", "emi full form"),
            "India utility full forms:\n• **UPI**: Unified Payments Interface\n• **GST**: Goods and Services Tax\n• **IFSC**: Indian Financial System Code\n• **EMI**: Equated Monthly Installment\n• **PAN**: Permanent Account Number."
        ),

        // Coding & Tech Basics
        QaEntry(
            listOf("what is kotlin", "kotlin", "android language"),
            "**Kotlin** Google ki official modern language hai Android apps ke liye — null-safe, concise aur Java ke saath 100% compatible."
        ),
        QaEntry(
            listOf("what is python", "python language"),
            "**Python** beginner-friendly, readable programming language hai jo AI, Data Science, automation aur web backend ke liye super popular hai."
        ),
        QaEntry(
            listOf("what is api", "api kya hai"),
            "**API** ek waiter ki tarah hota hai: aapka app request bhejta hai, server kaam karke JSON data wapas laata hai."
        ),
        QaEntry(
            listOf("what is ai", "artificial intelligence", "ai kya hai"),
            "**AI (Artificial Intelligence)** aise computer systems hain jo data se patterns seekh kar samajhna, likhna, sunna aur problem solve karna jaante hain."
        ),
        QaEntry(
            listOf("git command", "github", "git commit", "git push"),
            "Top Git commands:\n• `git status` — changes dekho\n• `git add .` — stage karo\n• `git commit -m \"msg\"` — save checkpoint\n• `git push` — GitHub par upload karo."
        ),

        // Fun, Jokes, Motivation & Quotes
        QaEntry(
            listOf("tell me a joke", "joke", "funny", "hasao", "chutkula"),
            "Teacher: Homework kyun nahi kiya?\nStudent: Sir, light nahi thi!\nTeacher: Toh candle jala kar padh lete.\nStudent: Sir, maachis nahi thi!\nTeacher: Kyun?\nStudent: Kyunki light chali gayi thi aur andhere mein mili hi nahi!"
        ),
        QaEntry(
            listOf("another joke", "ek aur joke", "one more joke"),
            "Programmer grocery store gaya. Wife boli: '1 litre doodh laana, aur agar ande milein toh 6 le aana.' Programmer 6 litre doodh lekar wapas aa gaya — 'Ande mil gaye the!'"
        ),
        QaEntry(
            listOf("motivate me", "motivation", "quote", "inspire", "himmat", "sad", "low feel"),
            "\"Chhote roz ke kadam hi bade sapne poore karte hain.\" Aaj perfect hone ki zaroorat nahi — bas kal se **1% better** bano. KRUZO AI ko aap par pura bharosa hai!"
        ),
        QaEntry(
            listOf("riddle", "paheli", "puzzle"),
            "Paheli: **Aisi kaunsi cheez hai jo jitni zyada aap lete ho, utni zyada chhod dete ho?**\nSocho... Answer: **Footsteps (Qadam)!**"
        ),
        QaEntry(
            listOf("fact", "interesting fact", "fun fact", "amazing fact", "rochak"),
            "Fun Fact: Octopus ke **3 dil (hearts)** aur **9 brains** hote hain — aur unka khoon blue color ka hota hai!"
        ),
        QaEntry(
            listOf("what to eat", "dinner idea", "lunch idea", "bhook", "hungry"),
            "Quick tasty ideas:\n• Dal chawal + papad\n• Paneer/Egg roll\n• Masala oats ya vegetable maggi\n• Curd rice + pickle\n• Chana chaat (high protein!)."
        ),
        QaEntry(
            listOf("birthday", "happy birthday"),
            "Happy Birthday! Wish you great health, sharp focus, dher saari khushiyan aur saare goals poora hone ka saal!"
        ),
        QaEntry(
            listOf("money saving", "save money", "bachat", "budget tip", "pocket money"),
            "**50-30-20 simple rule**:\n• 50% zaroorat (books, food, travel)\n• 30% wants (outings, snacks)\n• 20% savings/emergency.\nKoi bhi chhota expense (₹20 chai bhi) note karoge toh kharche apne aap control mein aate hain."
        ),
        QaEntry(
            listOf("emergency number", "police number", "ambulance", "helpline india"),
            "India Emergency Helplines:\n• **112** — All-in-one Emergency\n• **100** — Police\n• **102 / 108** — Ambulance\n• **101** — Fire\n• **1098** — Child Helpline\n• **1930** — Cyber Crime Helpline."
        ),
        QaEntry(
            listOf("translate thank you to hindi", "hindi for thank you"),
            "Thank you in Hindi = **Dhanyawad (धन्यवाद)** or **Shukriya (शुक्रिया)**."
        ),
        QaEntry(
            listOf("translate sorry to hindi", "hindi for sorry"),
            "Sorry in Hindi = **Maaf kijiye (माफ़ कीजिए)**."
        )
    )

    /**
     * Tries to answer a normal day-to-day question completely offline.
     * Returns null only when no utility formula or knowledge entry matches.
     */
    fun answer(raw: String, userName: String = "Friend"): String? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val p = cleaned.lowercase(Locale.US)

        // 1. Everyday offline calculators
        calculateGst(p)?.let { return it }
        calculateDiscount(p)?.let { return it }
        calculateSimpleInterest(p)?.let { return it }
        calculateBmi(p)?.let { return it }
        calculateAge(p)?.let { return it }
        calculatePercentage(p)?.let { return it }

        // 2. Direct phrase / keyword match scoring
        var bestEntry: QaEntry? = null
        var bestScore = 0

        for (entry in entries) {
            var score = 0
            for (kw in entry.keywords) {
                if (kw.contains(" ")) {
                    if (p.contains(kw)) score += 4
                } else {
                    if (Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(p)) {
                        score += 2
                    } else if (kw.length >= 5 && p.contains(kw)) {
                        score += 1
                    }
                }
            }
            val hitThreshold = if (entry.minMatches <= 1) score >= 2 else score >= entry.minMatches * 2
            if (hitThreshold && score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }

        return bestEntry?.reply?.replace("{name}", userName.ifBlank { "Friend" })
    }

    private fun calculateGst(p: String): String? {
        val m = Regex("gst\\s+(?:of\\s+)?(\\d+(?:\\.\\d+)?)\\s*%?\\s+(?:on|for|of)\\s+(\\d+(?:\\.\\d+)?)").find(p)
            ?: Regex("gst\\s+(?:on|for)\\s+(\\d+(?:\\.\\d+)?)(?:\\s+(?:at|@)?\\s*(\\d+(?:\\.\\d+)?)\\s*%?)?").find(p)
            ?: return null

        val isRateFirst = p.indexOf("on") > p.indexOf("gst") && m.groupValues[1].toDoubleOrNull()?.let { it <= 50 } == true && p.contains("%")
        val amount: Double
        val rate: Double
        if (isRateFirst) {
            rate = m.groupValues[1].toDoubleOrNull() ?: 18.0
            amount = m.groupValues[2].toDoubleOrNull() ?: return null
        } else {
            amount = m.groupValues[1].toDoubleOrNull() ?: return null
            rate = m.groupValues[2].toDoubleOrNull() ?: 18.0
        }
        val tax = amount * (rate / 100.0)
        val total = amount + tax
        return "GST (${cleanNum(rate)}%) on ₹${cleanNum(amount)} = **₹${cleanNum(tax)}**.\nTotal amount = **₹${cleanNum(total)}**."
    }

    private fun calculateDiscount(p: String): String? {
        val m = Regex("(\\d+(?:\\.\\d+)?)\\s*%\\s*(?:off|discount)\\s*(?:on|of)?\\s*₹?(\\d+(?:\\.\\d+)?)").find(p)
            ?: return null
        val pct = m.groupValues[1].toDoubleOrNull() ?: return null
        val price = m.groupValues[2].toDoubleOrNull() ?: return null
        val saved = price * (pct / 100.0)
        val finalPrice = price - saved
        return "You save **₹${cleanNum(saved)}** (${cleanNum(pct)}% off ₹${cleanNum(price)}).\nFinal price = **₹${cleanNum(finalPrice)}**."
    }

    private fun calculateSimpleInterest(p: String): String? {
        if (!p.contains("interest") && !p.contains("si ")) return null
        val nums = Regex("(\\d+(?:\\.\\d+)?)").findAll(p).mapNotNull { it.groupValues[1].toDoubleOrNull() }.toList()
        if (nums.size < 3) return null
        val principal = nums[0]
        val rate = nums[1]
        val years = nums[2]
        val si = (principal * rate * years) / 100.0
        val total = principal + si
        val ci = principal * (1 + rate / 100.0).pow(years) - principal
        return "For P=₹${cleanNum(principal)}, R=${cleanNum(rate)}%, T=${cleanNum(years)} yr:\n• Simple Interest: **₹${cleanNum(si)}** (Total ₹${cleanNum(total)})\n• Compound Interest (annual): **₹${cleanNum(ci)}**."
    }

    private fun calculateBmi(p: String): String? {
        if (!p.contains("bmi")) return null
        val wt = Regex("(\\d+(?:\\.\\d+)?)\\s*kg").find(p)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
        val cm = Regex("(\\d+(?:\\.\\d+)?)\\s*cm").find(p)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
        val m = cm / 100.0
        if (m <= 0.4) return null
        val bmi = wt / (m * m)
        val label = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy weight"
            bmi < 30.0 -> "Overweight"
            else -> "Obese range"
        }
        return "Your BMI is **${String.format(Locale.US, "%.1f", bmi)}** ($label). Ye sirf general indicator hai — medical advice ke liye doctor se milein."
    }

    private fun calculateAge(p: String): String? {
        val m = Regex("(?:born\\s+in|age\\s+from|age)\\s*(19\\d{2}|20\\d{2})").find(p) ?: return null
        val birthYear = m.groupValues[1].toIntOrNull() ?: return null
        val nowYear = Calendar.getInstance().get(Calendar.YEAR)
        if (birthYear > nowYear) return "That year is in the future!"
        val age = nowYear - birthYear
        return "Agar aap $birthYear mein born hue the, toh $nowYear mein aapki age lagbhag **$age saal** hai."
    }

    private fun calculatePercentage(p: String): String? {
        val m = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:out of|/)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:in\\s*)?(?:%|percent|percentage)?").find(p)
            ?: return null
        if (!p.contains("percent") && !p.contains("%") && !p.contains("marks") && !p.contains("score")) return null
        val got = m.groupValues[1].toDoubleOrNull() ?: return null
        val total = m.groupValues[2].toDoubleOrNull() ?: return null
        if (total <= 0) return null
        val pct = (got / total) * 100.0
        return "${cleanNum(got)} out of ${cleanNum(total)} = **${String.format(Locale.US, "%.2f", pct)}%**!"
    }

    private fun cleanNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString()
        else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}
