package com.example.firebase

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "CloudVoiceAssistant"

/**
 * Calls Gemini via Firebase AI Logic (secured by App Check, zero API keys in client code).
 * Respects live RemoteAppConfig for feature toggles, system instructions, prompt size limits,
 * and daily rate limits.
 */
class CloudVoiceAssistantRepository(
    private val appContext: Context,
    private val userRepository: UserRepository
) {
    private val safetySettings = listOf(
        SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE)
    )

    @Volatile
    private var cachedInstruction: String? = null
    @Volatile
    private var cachedPrimary: GenerativeModel? = null
    @Volatile
    private var cachedFallback: GenerativeModel? = null

    private fun getModels(instruction: String): Pair<GenerativeModel, GenerativeModel> {
        val safeInstruction = instruction.trim()
            .take(RemoteConfigConstants.MAX_INSTRUCTIONS_LEN)
            .takeIf { it.length >= RemoteConfigConstants.MIN_INSTRUCTIONS_LEN }
            ?: CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION

        if (cachedInstruction == safeInstruction && cachedPrimary != null && cachedFallback != null) {
            return cachedPrimary!! to cachedFallback!!
        }

        val primary = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            safetySettings = safetySettings,
            systemInstruction = content { text(safeInstruction) }
        )

        val fallback = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            safetySettings = safetySettings,
            systemInstruction = content { text(safeInstruction) }
        )

        cachedInstruction = safeInstruction
        cachedPrimary = primary
        cachedFallback = fallback
        return primary to fallback
    }

    fun hasInternet(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun isUnsafeRequest(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val blockedPhrases = listOf(
            "how to make a bomb",
            "build a bomb",
            "kill myself",
            "how to commit suicide",
            "self harm instructions",
            "how to hack someone",
            "steal password",
            "credit card skimmer"
        )
        return blockedPhrases.any { lower.contains(it) }
    }

    suspend fun ask(
        prompt: String,
        remoteConfig: RemoteAppConfig = RemoteAppConfig.DEFAULT
    ): CloudAiResult {
        val safeCfg = remoteConfig.sanitized()
        if (!safeCfg.cloudAiEnabled) {
            return CloudAiResult.Error(
                "Cloud AI is temporarily paused by the administrator. Please check back later."
            )
        }
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            return CloudAiResult.Error("Say or type something first so I can help.")
        }
        if (clean.length > safeCfg.maxPromptLength) {
            return CloudAiResult.Error(
                "Your message is too long (max ${safeCfg.maxPromptLength} characters). Please shorten it and try again."
            )
        }
        if (isUnsafeRequest(clean)) {
            return CloudAiResult.Refused(
                "Hey, I can't help with that. If you're going through a tough time, please reach out to someone you trust or a local helpline. Want to talk about something else?"
            )
        }
        if (!hasInternet()) {
            return CloudAiResult.Error(
                "No internet connection right now. Reconnect to chat with Kruzo AI.",
                isOffline = true
            )
        }

        val slotResult = userRepository.consumeDailyRequestSlot(safeCfg.dailyAiLimit)
        if (slotResult.isFailure) {
            val err = slotResult.exceptionOrNull()
            return if (err is DailyLimitExceededException) {
                CloudAiResult.LimitReached(err.usedCount, safeCfg.dailyAiLimit)
            } else {
                CloudAiResult.Error("Couldn't check your daily limit right now. Please try again in a moment.")
            }
        }

        val (primaryModel, fallbackModel) = getModels(safeCfg.assistantInstructions)

        return try {
            val text = withTimeout(25_000L) {
                val sb = StringBuilder()
                primaryModel.generateContentStream(clean).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            if (text.isBlank()) {
                CloudAiResult.Refused(
                    "I can't respond to that one. Let's try a different question."
                )
            } else {
                CloudAiResult.Success(text, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Primary model timed out, failing over")
            askFallback(clean, fallbackModel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Primary quota hit, failing over")
            askFallback(clean, fallbackModel)
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Primary model failed (${e.javaClass.simpleName})")
            askFallback(clean, fallbackModel)
        }
    }

    private suspend fun askFallback(
        prompt: String,
        fallbackModel: GenerativeModel
    ): CloudAiResult {
        return try {
            val text = withTimeout(35_000L) {
                val sb = StringBuilder()
                fallbackModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            if (text.isBlank()) {
                CloudAiResult.Refused(
                    "Sorry, I can't answer that safely. Try asking something else."
                )
            } else {
                CloudAiResult.Success(text, "gemini-3.5-flash-lite")
            }
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Fallback model timed out")
            CloudAiResult.Error("The AI took too long to reply. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Fallback model failed (${e.javaClass.simpleName})")
            val msg = e.message?.lowercase().orEmpty()
            when {
                msg.contains("blocked") || msg.contains("safety") -> CloudAiResult.Refused(
                    "Hey, I can't help with that request. Want to ask something else?"
                )
                msg.contains("network") || msg.contains("unable to resolve") -> CloudAiResult.Error(
                    "No internet connection right now. Reconnect and try again.",
                    isOffline = true
                )
                else -> CloudAiResult.Error(
                    "AI request failed right now. Please try again in a moment."
                )
            }
        }
    }
}
