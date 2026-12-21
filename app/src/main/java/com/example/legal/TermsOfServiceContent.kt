package com.example.legal

/**
 * Easy-to-edit Terms of Service tailored specifically to Kruzo AI (com.aistudio.kruzoai.vqxkzm).
 * Replace every [PLACEHOLDER] before publishing.
 */
object TermsOfServiceContent {
    val document = LegalDocument(
        title = "Terms of Service",
        lastUpdated = "December 22, 2026",
        intro = "These Terms of Service (\"Terms\") govern your use of Kruzo AI (com.aistudio.kruzoai.vqxkzm), provided by [COMPANY_NAME] (\"we\", \"our\", or \"us\"). By checking the consent boxes and accessing Kruzo AI, you agree to these Terms and our Privacy Policy.",
        sections = listOf(
            LegalSection(
                id = "eligibility_consent",
                title = "1. Eligibility & Consent Gate",
                paragraphs = listOf(
                    "Minimum Age: You must be at least [MINIMUM_AGE] years old (and legally able to enter a binding agreement, or have valid parental/guardian permission where permitted by law) to use Kruzo AI.",
                    "Required Consents: Before entering the app, you must explicitly accept these Terms of Service and our Privacy Policy, consent to third-party AI voice processing, and confirm your age bracket.",
                    "Account Security: You are responsible for maintaining access to your Google account and securing your device."
                )
            ),
            LegalSection(
                id = "ai_accuracy",
                title = "2. AI Nature & Accuracy Disclaimer",
                paragraphs = listOf(
                    "You are interacting with AI: Kruzo AI uses large language models, media generation models, and voice synthesis (including Google Gemini via Firebase AI Logic, optional third-party BYOK providers, and local offline heuristics).",
                    "AI can make mistakes: Responses, generated images/videos, quiz explanations, OCR scans, summaries, math/science steps, and study plans can be inaccurate, fabricated, incomplete, or outdated. Always double-check important facts against authoritative sources."
                )
            ),
            LegalSection(
                id = "not_professional_advice",
                title = "3. Not Professional Advice",
                paragraphs = listOf(
                    "Kruzo AI is a general-purpose AI companion, study helper, and productivity tool. It does not provide medical, psychological, legal, financial, tax, or investment advice.",
                    "Study & Exam Tools: Daily plans, quizzes, mock tests, and AI explanations are for practice only and do not guarantee academic or exam outcomes.",
                    "Pocket Expense / Budget Tracker & Utility Calculations: Provided purely for personal organization; verify all financial, tax, or GST calculations independently.",
                    "Emergencies: Do not rely on Kruzo AI in medical, safety, or mental-health emergencies. Contact local emergency services immediately."
                )
            ),
            LegalSection(
                id = "quotas_byok",
                title = "4. Cloud Quotas, Availability & BYOK Mode",
                paragraphs = listOf(
                    "Daily Quota: Built-in cloud AI usage is subject to a daily fair-use limit of 50 cloud AI requests per UTC day per user. We may adjust limits, switch between primary and fallback AI models, or modify cloud features at any time.",
                    "No Circumvention: You may not bypass daily quotas, App Check security verification, or delete and recreate accounts to evade usage limits.",
                    "BYOK (Bring Your Own Key): If you enter your own API key (Gemini—including Live Voice and Image/Video generation—OpenAI, Groq, OpenRouter, or Custom OpenAI-compatible endpoints), you are solely responsible for complying with that provider's terms, managing your API keys, and paying any fees or usage charges billed by that provider."
                )
            ),
            LegalSection(
                id = "acceptable_use",
                title = "5. Acceptable Use Rules",
                paragraphs = listOf(
                    "You agree not to use Kruzo AI to violate any applicable law or infringe the intellectual property, privacy, or other rights of others.",
                    "You agree not to generate, request, or distribute content involving child sexual abuse or exploitation, self-harm encouragement, non-consensual sexual content, harassment, hate speech, fraud, or dangerous/illegal acts.",
                    "You agree not to probe, reverse-engineer, bypass security rules, overload servers, tamper with Firebase App Check, or interfere with other users' access to the service.",
                    "You agree not to misrepresent AI-generated output (including AI-generated images or videos) as human-verified professional advice, authentic documentary footage, or official institutional material.",
                    "We may suspend or terminate access if you violate these rules or abuse the platform."
                )
            ),
            LegalSection(
                id = "permissions_safety",
                title = "6. Permissions, Overlay & Safe Device Use",
                paragraphs = listOf(
                    "Device Features: Features such as Voice Assistant, Neural Lens camera scanning, Focus alarms, and the Floating Companion Overlay depend on your device hardware, OS permissions, and internet connectivity.",
                    "Safe Use: Do not interact with Neural Lens, Chat, or the Floating Overlay while driving, operating machinery, or in any situation requiring full physical attention. You are responsible for ensuring that scanning text or images with Neural Lens respects privacy, confidentiality, and copyright laws."
                )
            ),
            LegalSection(
                id = "content_ip",
                title = "7. Your Content & Intellectual Property",
                paragraphs = listOf(
                    "Your Content: You retain ownership of the text prompts, voice notes, custom system prompts, study entries, and images you create or submit (\"User Content\"). You grant us (and our infrastructure/AI providers) a limited license to process your User Content solely as needed to operate, secure, and deliver Kruzo AI features to you.",
                    "App IP: Kruzo AI's software, visual design, themes, companion animations, offline voice assets, branding, and documentation are owned by [COMPANY_NAME] or its licensors and are protected by applicable intellectual property laws."
                )
            ),
            LegalSection(
                id = "termination_deletion",
                title = "8. Termination & Account Deletion",
                paragraphs = listOf(
                    "By You: You may stop using Kruzo AI at any time and permanently delete your cloud account and data via Account & Privacy → Delete my account and all data, and wipe local data via Trust & Privacy Controls.",
                    "By Us: We may modify, suspend, or discontinue any part of Kruzo AI (including cloud AI access) at any time, or terminate your account for violating these Terms."
                )
            ),
            LegalSection(
                id = "disclaimers_liability",
                title = "9. Disclaimers & Limitation of Liability",
                paragraphs = listOf(
                    "\"AS IS\" Service: To the fullest extent permitted by applicable law, Kruzo AI is provided \"AS IS\" and \"AS AVAILABLE\", without warranties of any kind, whether express, implied, or statutory (including merchantability, fitness for a particular purpose, accuracy, or uninterrupted availability).",
                    "Limitation of Liability: To the fullest extent permitted by applicable law, [COMPANY_NAME] will not be liable for any indirect, incidental, special, consequential, or punitive damages, or any loss of data, grades, opportunities, or profits arising from your use of Kruzo AI, reliance on AI outputs, third-party BYOK providers, or network/service outages. Where liability cannot be excluded by law, our total aggregate liability will not exceed the amount you paid us (if any) for Kruzo AI in the 12 months preceding the claim."
                )
            ),
            LegalSection(
                id = "governing_law_contact",
                title = "10. Governing Law, Changes & Contact",
                paragraphs = listOf(
                    "Governing Law: These Terms are governed by [GOVERNING_LAW], without regard to conflict-of-law principles, except where mandatory consumer protection laws in your jurisdiction apply.",
                    "Updates: We may update these Terms from time to time. Continued use after updates take effect (and re-confirmation where prompted) constitutes acceptance of the updated Terms.",
                    "Operator: [COMPANY_NAME]",
                    "Email: [CONTACT_EMAIL]",
                    "Mailing Address: [MAILING_ADDRESS]"
                )
            )
        )
    )
}
