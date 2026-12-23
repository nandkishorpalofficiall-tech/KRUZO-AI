package com.example.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
import androidx.core.content.ContextCompat
import com.example.data.AiProvider
import com.example.data.ChatMessage
import com.example.data.ConnectionTestState
import com.example.data.GoalCategory
import com.example.data.GoalMilestone
import com.example.data.KruzoConfig
import com.example.data.KruzoOfflineBrain
import com.example.data.KruzoStore
import com.example.data.LIVE_SESSION_FALLBACK_REPLY
import com.example.data.OFFLINE_GREETING_REPLY
import com.example.data.OfflineSmartTools
import com.example.data.VoiceGender
import com.example.data.VoicePackState
import com.example.data.VoiceTone
import com.example.data.VoiceType
import com.example.data.buildOfflineVoicePackPhrases
import com.example.data.computePauseMultiplier
import com.example.data.computeWarmPitch
import com.example.data.computeWarmRate
import com.example.data.offlineGoalBreakdown
import com.example.data.parseGoalMilestonesFromText
import com.example.data.todayIsoDate
import com.example.firebase.EmailOtpAuthHelper
import kotlinx.coroutines.CoroutineScope
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

class KruzoEngine(
    private val context: Context,
    private val store: KruzoStore
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private var tts: TextToSpeech? = runCatching { TextToSpeech(context, this) }.getOrNull()
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null

    val isListening = MutableStateFlow(false)
    val isSpeaking = MutableStateFlow(false)
    val isThinking = MutableStateFlow(false)
    val liveConnected = MutableStateFlow(false)
    val audioLevel = MutableStateFlow(0f)
    val isVoiceMuted = MutableStateFlow(false)
    var onVoiceUsageSeconds: ((Int) -> Unit)? = null

    private var socket: WebSocket? = null
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    private var liveJob: Job? = null
    private var studioJob: Job? = null
    private var studioTrack: AudioTrack? = null
    private var workerPlayer: MediaPlayer? = null
    private var workerAudioFile: File? = null
    private var voicePackJob: Job? = null
    private val ttsScope = CoroutineScope(Dispatchers.IO + Job())

    private val studioCacheDir: File by lazy {
        File(context.cacheDir, "kruzo_tts_cache").apply { mkdirs() }
    }

    val activeVoiceLabel = MutableStateFlow("Fola (Google AI Studio)")
    val activeVoiceIsNeural = MutableStateFlow(true)
    val voicePackState = MutableStateFlow(VoicePackState())

    private var selectedVoiceMatchesGender = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            AudioAttributes.USAGE_ASSISTANT
                        } else {
                            AudioAttributes.USAGE_MEDIA
                        }
                    )
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            selectBestTtsVoice(currentVoiceGender, currentVoiceLocale)
            tts?.setSpeechRate(naturalRateFor(currentTtsRate))
            tts?.setPitch(effectivePitchFor(currentVoiceGender, currentTtsPitch, selectedVoiceMatchesGender))
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    isSpeaking.value = true
                }

                override fun onDone(id: String?) {
                    if (id == lastUtteranceId) {
                        isSpeaking.value = false
                        audioLevel.value = 0f
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == lastUtteranceId) {
                        isSpeaking.value = false
                        audioLevel.value = 0f
                    }
                }
            })
        }
    }

    private var currentTtsRate = 0.96f
    private var currentTtsPitch = 1.0f
    private var currentVoiceWarmth = 0.65f
    private var currentVoiceTone = VoiceTone.PHONE_CALL
    private var currentVoiceGender = VoiceGender.FEMALE
    private var currentVoiceType = VoiceType.FOLA
    private var currentVoiceLocale = "en-IN"
    private var lastUtteranceId: String = ""

    fun applyVoiceTuning(
        rate: Float,
        pitch: Float,
        gender: VoiceGender = currentVoiceGender,
        localeTag: String = currentVoiceLocale,
        voiceName: String? = null,
        warmth: Float = currentVoiceWarmth,
        tone: VoiceTone = currentVoiceTone
    ) {
        currentTtsRate = rate.coerceIn(0.72f, 1.35f)
        currentTtsPitch = pitch.coerceIn(0.86f, 1.14f)
        currentVoiceWarmth = warmth.coerceIn(0f, 1f)
        currentVoiceTone = tone
        currentVoiceGender = gender
        currentVoiceType = VoiceType.fromGeminiName(voiceName ?: currentVoiceType.geminiName, gender)
            .let { if (it.gender == gender) it else VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender) }
        currentVoiceLocale = localeTag
        if (ttsReady) {
            selectBestTtsVoice(gender, localeTag)
        }
        tts?.setSpeechRate(naturalRateFor(currentTtsRate))
        tts?.setPitch(effectivePitchFor(gender, currentTtsPitch, selectedVoiceMatchesGender))
    }

    private fun naturalRateFor(userRate: Float): Float {
        return computeWarmRate(userRate, currentVoiceWarmth, currentVoiceType, currentVoiceTone)
    }

    private fun effectivePitchFor(
        gender: VoiceGender,
        userPitch: Float,
        matchedNativeGender: Boolean
    ): Float {
        return computeWarmPitch(
            userPitch = userPitch,
            warmth = currentVoiceWarmth,
            gender = gender,
            voiceType = currentVoiceType,
            tone = currentVoiceTone,
            matchedNativeGender = matchedNativeGender
        )
    }

    private fun selectBestTtsVoice(gender: VoiceGender, localeTag: String) {
        val voices = runCatching { tts?.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) {
            selectedVoiceMatchesGender = false
            return
        }
        val wantsHindi = localeTag.startsWith("hi", ignoreCase = true)
        val online = isOnline()

        // Known Google / Android TTS neural & gender voice identifiers
        val femaleTokens = listOf(
            "female", "woman", "samantha", "karen", "tessa", "veena", "lekha", "moira",
            "en-in-x-ene", "en-in-x-ena", "en-in-x-end", "en-us-x-tpf", "en-us-x-sfg",
            "en-us-x-iob", "en-us-x-iog", "en-gb-x-gba", "en-gb-x-gbc",
            "hi-in-x-hia", "hi-in-x-hid", "hi-in-x-cfn", "f0"
        )
        val maleTokens = listOf(
            "male", "man", "daniel", "alex", "rishi", "prabhat", "madhur", "aaron",
            "en-in-x-enc", "en-in-x-enb", "en-in-x-eni", "en-us-x-tpd", "en-us-x-iom",
            "en-us-x-iol", "en-gb-x-gbb", "en-gb-x-gbd", "en-gb-x-rjs",
            "hi-in-x-hic", "hi-in-x-hie", "hi-in-x-hif", "m0"
        )

        fun matchesGender(v: Voice): Boolean {
            val n = v.name.lowercase(Locale.US)
            return if (gender == VoiceGender.FEMALE) {
                femaleTokens.any { n.contains(it) } && !n.contains("-male")
            } else {
                maleTokens.any { n.contains(it) } && !n.contains("female")
            }
        }

        val installedVoices = voices.filter { v ->
            val features = runCatching { v.features }.getOrNull().orEmpty()
            val notInstalled = features.any {
                it.equals(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED, ignoreCase = true) ||
                    it.contains("notInstalled", ignoreCase = true)
            }
            !notInstalled && (!v.isNetworkConnectionRequired || online)
        }.ifEmpty { voices.toList() }

        val candidates = installedVoices.filter { v ->
            if (wantsHindi) v.locale.language == "hi"
            else v.locale.language == "en"
        }.ifEmpty { installedVoices }

        val best = candidates.sortedByDescending { v ->
            val n = v.name.lowercase(Locale.US)
            val genderBonus = if (matchesGender(v)) 50 else 0
            val qualityBonus = when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> 34
                v.quality >= Voice.QUALITY_HIGH -> 26
                v.quality >= Voice.QUALITY_NORMAL -> 10
                else -> 0
            }
            val neuralBonus = when {
                n.contains("neural") || n.contains("wavenet") -> 28
                n.contains("network") -> 22
                n.contains("studio") || n.contains("enhanced") || n.contains("premium") -> 20
                else -> 0
            }
            val indiaBonus = if (v.locale.country.equals("IN", ignoreCase = true)) 18
            else if (v.locale.country.equals("US", ignoreCase = true) || v.locale.country.equals("GB", ignoreCase = true)) 8
            else 0
            val latencyPenalty = if (v.latency >= Voice.LATENCY_VERY_HIGH) -6 else 0
            genderBonus + qualityBonus + neuralBonus + indiaBonus + latencyPenalty
        }.firstOrNull()

        if (best != null) {
            selectedVoiceMatchesGender = matchesGender(best)
            val isNeural = best.quality >= Voice.QUALITY_HIGH ||
                best.name.contains("network", true) ||
                best.name.contains("neural", true) ||
                best.name.contains("wavenet", true) ||
                best.name.contains("enhanced", true)
            activeVoiceIsNeural.value = isNeural
            val country = best.locale.country.uppercase(Locale.US).ifBlank { "EN" }
            activeVoiceLabel.value = if (isNeural) {
                "Natural HD ${gender.label} ($country)"
            } else {
                "Standard ${gender.label} ($country) • Tap to upgrade"
            }
            runCatching { tts?.voice = best }
        }
    }

    fun setVoiceMuted(muted: Boolean) {
        isVoiceMuted.value = muted
        if (muted) stopSpeaking()
    }

    fun toggleVoiceMute() {
        setVoiceMuted(!isVoiceMuted.value)
    }

    private fun estimateSpokenSeconds(text: String): Int {
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return (words / 2.4).toInt().coerceIn(3, 90)
    }

    /**
     * Plays human voice audio by calling `POST ${EMAIL_OTP_BASE_URL}/tts` on the Cloudflare Worker.
     * Supports raw audio streams (`audio/mpeg`, `audio/wav`, `audio/ogg`, `audio/mp4`, `audio/pcm`),
     * and JSON base64 audio payloads. Respects [isVoiceMuted] and falls back cleanly to Android
     * [TextToSpeech] (preferring Indian English `en-IN` or Hindi `hi-IN`) if the fetch or playback fails.
     */
    fun playHumanVoice(text: String, cfg: KruzoConfig? = null, localeOverride: String? = null) {
        if (isVoiceMuted.value) return
        val spokenText = humanizeForSpeech(text)
        if (spokenText.isEmpty()) return

        if (!localeOverride.isNullOrBlank()) {
            currentVoiceLocale = localeOverride
        }
        val gender = cfg?.voiceGender ?: currentVoiceGender
        val voiceType = VoiceType.fromGeminiName(cfg?.geminiVoiceName ?: currentVoiceType.geminiName, gender)
            .let { if (cfg != null && it.gender != gender) VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender) else it }
        val voiceName = resolveStudioVoiceName(gender, voiceType.geminiName)
        val tone = cfg?.voiceTone ?: currentVoiceTone
        val canCallWorker = cfg?.forceOfflineMode != true && isOnline() && spokenText.length <= 1200

        currentVoiceType = voiceType
        currentVoiceTone = tone
        currentVoiceGender = gender

        stopSpeaking()

        val estimatedSec = estimateSpokenSeconds(spokenText)
        if (!canCallWorker) {
            onVoiceUsageSeconds?.invoke(estimatedSec)
            speakWithLocalNeuralTts(spokenText, gender, voiceName)
            return
        }

        val endpoint = EmailOtpAuthHelper.buildEndpointUrl(EmailOtpAuthHelper.resolveBaseUrl(), "tts")
        studioJob = ttsScope.launch {
            val played = fetchAndPlayWorkerTts(
                endpoint = endpoint,
                text = spokenText,
                onPlaybackFailure = {
                    mainHandler.post {
                        if (!isVoiceMuted.value) {
                            onVoiceUsageSeconds?.invoke(estimatedSec)
                            speakWithLocalNeuralTts(spokenText, gender, voiceName)
                        }
                    }
                }
            )
            if (played && !isVoiceMuted.value) {
                onVoiceUsageSeconds?.invoke(estimatedSec)
            } else if (!played && isActive && !isVoiceMuted.value) {
                mainHandler.post {
                    if (!isVoiceMuted.value) {
                        onVoiceUsageSeconds?.invoke(estimatedSec)
                        speakWithLocalNeuralTts(spokenText, gender, voiceName)
                    }
                }
            }
        }
    }

    private fun fetchAndPlayWorkerTts(
        endpoint: String,
        text: String,
        onPlaybackFailure: () -> Unit
    ): Boolean {
        return runCatching {
            val payload = JSONObject().put("text", text).toString()
            val req = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                val body = resp.body ?: return false
                val bytes = body.bytes()
                if (bytes.isEmpty() || isVoiceMuted.value) return false

                if (contentType.contains("application/json")) {
                    val json = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
                        ?: return false
                    val b64 = json.optString("audio").ifBlank {
                        json.optString("audioBase64").ifBlank { json.optString("data") }
                    }
                    if (b64.isBlank()) return false
                    val decoded = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                        ?: return false
                    if (decoded.isEmpty()) return false
                    val mime = json.optString("mimeType").ifBlank {
                        json.optString("contentType")
                    }.lowercase(Locale.US)
                    return dispatchWorkerAudioBytes(decoded, mime, onPlaybackFailure)
                }

                if (contentType.startsWith("audio/")) {
                    return dispatchWorkerAudioBytes(bytes, contentType, onPlaybackFailure)
                }

                false
            }
        }.getOrDefault(false)
    }

    private fun dispatchWorkerAudioBytes(
        bytes: ByteArray,
        contentType: String,
        onPlaybackFailure: () -> Unit
    ): Boolean {
        if (isVoiceMuted.value) return true
        return if (contentType.contains("pcm") || contentType.contains("l16")) {
            activeVoiceIsNeural.value = true
            activeVoiceLabel.value = "Human Voice • Cloud"
            playPcmBytes(bytes)
            true
        } else {
            val ext = when {
                contentType.contains("wav") -> ".wav"
                contentType.contains("ogg") -> ".ogg"
                contentType.contains("mp4") || contentType.contains("m4a") -> ".m4a"
                else -> ".mp3"
            }
            playAudioBytesWithMediaPlayer(bytes, ext, onPlaybackFailure)
        }
    }

    private fun playAudioBytesWithMediaPlayer(
        bytes: ByteArray,
        extension: String,
        onPlaybackFailure: () -> Unit
    ): Boolean {
        if (isVoiceMuted.value) return true
        val tempFile = runCatching {
            File.createTempFile("kruzo_worker_tts_", extension, context.cacheDir).apply {
                writeBytes(bytes)
            }
        }.getOrNull() ?: return false

        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            AudioAttributes.USAGE_ASSISTANT
                        } else {
                            AudioAttributes.USAGE_MEDIA
                        }
                    )
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(tempFile.absolutePath)
            mp.setOnCompletionListener { player ->
                runCatching { player.release() }
                runCatching { tempFile.delete() }
                if (workerPlayer === player) {
                    workerPlayer = null
                    workerAudioFile = null
                    isSpeaking.value = false
                    audioLevel.value = 0f
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                runCatching { player.release() }
                runCatching { tempFile.delete() }
                if (workerPlayer === player) {
                    workerPlayer = null
                    workerAudioFile = null
                    isSpeaking.value = false
                    audioLevel.value = 0f
                }
                onPlaybackFailure()
                true
            }
            mp.prepare()
            if (isVoiceMuted.value) {
                runCatching { mp.release() }
                runCatching { tempFile.delete() }
                return true
            }
            workerPlayer = mp
            workerAudioFile = tempFile
            activeVoiceIsNeural.value = true
            activeVoiceLabel.value = "Human Voice • Cloud"
            isSpeaking.value = true
            audioLevel.value = 0.45f
            mp.start()
            true
        } catch (_: Exception) {
            runCatching { mp.release() }
            runCatching { tempFile.delete() }
            if (workerPlayer === mp) {
                workerPlayer = null
                workerAudioFile = null
                isSpeaking.value = false
                audioLevel.value = 0f
            }
            false
        }
    }

    fun speak(text: String, cfg: KruzoConfig? = null) {
        if (isVoiceMuted.value) return
        val spokenText = humanizeForSpeech(text)
        if (spokenText.isEmpty()) return

        val gender = cfg?.voiceGender ?: currentVoiceGender
        val voiceType = VoiceType.fromGeminiName(cfg?.geminiVoiceName ?: currentVoiceType.geminiName, gender)
            .let { if (cfg != null && it.gender != gender) VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender) else it }
        val voiceName = resolveStudioVoiceName(gender, voiceType.geminiName)
        val warmth = (cfg?.voiceWarmth ?: currentVoiceWarmth).coerceIn(0f, 1f)
        val tone = cfg?.voiceTone ?: currentVoiceTone
        val styleTag = "${tone.name.lowercase(Locale.US)}_w${(warmth * 10).toInt()}"
        val geminiKey = cfg?.apiKeys?.get(AiProvider.GEMINI)?.trim().orEmpty()
        val canCallStudioCloud = cfg != null &&
            !cfg.forceOfflineMode &&
            isOnline() &&
            geminiKey.isNotBlank()

        currentVoiceType = voiceType
        currentVoiceWarmth = warmth
        currentVoiceTone = tone
        currentVoiceGender = gender

        stopSpeaking()

        // 1. Always check local offline cache first (instant, zero data, works offline!)
        val cachedFile = studioCacheFile(voiceName, spokenText, styleTag)
        if (cachedFile.exists() && cachedFile.length() > 100L) {
            activeVoiceIsNeural.value = true
            activeVoiceLabel.value = "Google AI Studio • $voiceName • ${tone.label} (Offline)"
            playCachedPcmFile(cachedFile, voiceName)
            return
        }

        // 2. If online with Gemini API key, synthesize real studio voice & cache it for offline use
        if (canCallStudioCloud && spokenText.length <= 1200) {
            studioJob = ttsScope.launch {
                val pcm = fetchGeminiStudioTtsPcm(
                    apiKey = geminiKey,
                    voiceName = voiceName,
                    text = spokenText,
                    tone = tone,
                    warmth = warmth
                )
                if (pcm != null && pcm.isNotEmpty()) {
                    runCatching {
                        cachedFile.writeBytes(pcm)
                        trimStudioCacheIfNeeded()
                    }
                    activeVoiceIsNeural.value = true
                    activeVoiceLabel.value = "Google AI Studio • $voiceName • ${tone.label} (Cached)"
                    playPcmBytes(pcm)
                } else if (isActive && !isVoiceMuted.value) {
                    mainHandler.post {
                        if (!isVoiceMuted.value) {
                            playHumanVoice(text, cfg)
                        }
                    }
                }
            }
            return
        }

        // 3. Call Cloudflare Worker /tts human voice (with automatic TextToSpeech fallback)
        if (cfg?.forceOfflineMode != true && isOnline() && spokenText.length <= 1200) {
            playHumanVoice(text, cfg)
            return
        }

        // 4. Offline & uncached fallback: natural human-paced Android neural TTS tuned to voice style
        speakWithLocalNeuralTts(spokenText, gender, voiceName)
    }

    private fun resolveStudioVoiceName(gender: VoiceGender, configuredVoice: String?): String {
        val picked = VoiceType.fromGeminiName(configuredVoice, gender)
        return if (picked.gender == gender) picked.geminiName else gender.defaultGeminiVoice
    }

    private fun studioCacheFile(voiceName: String, spokenText: String, styleTag: String = "phonecall_v2"): File {
        val key = buildStudioVoiceCacheKey(voiceName, spokenText, styleTag)
        return File(studioCacheDir, "$key.pcm")
    }

    private fun styleTagFor(tone: VoiceTone, warmth: Float): String =
        "${tone.name.lowercase(Locale.US)}_w${(warmth.coerceIn(0f, 1f) * 10).toInt()}"

    fun refreshVoicePackStatus(cfg: KruzoConfig) {
        if (voicePackState.value.isDownloading) return
        val gender = cfg.voiceGender
        val voiceType = VoiceType.fromGeminiName(cfg.geminiVoiceName, gender)
            .let { if (it.gender == gender) it else VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender) }
        val voiceName = resolveStudioVoiceName(gender, voiceType.geminiName)
        val tone = cfg.voiceTone
        val styleTag = styleTagFor(tone, cfg.voiceWarmth)
        val phrases = buildOfflineVoicePackPhrases(cfg.userName, voiceName, tone)
        val cached = phrases.count { phrase ->
            val f = studioCacheFile(voiceName, humanizeForSpeech(phrase), styleTag)
            f.exists() && f.length() > 100L
        }
        val status = when {
            cached == phrases.size -> "All ${phrases.size} $voiceName clips ready offline."
            cached > 0 -> "$cached of ${phrases.size} $voiceName clips saved offline."
            else -> "Not downloaded yet for $voiceName (${tone.label})."
        }
        voicePackState.value = VoicePackState(
            isDownloading = false,
            cachedCount = cached,
            totalCount = phrases.size,
            voiceName = voiceName,
            toneLabel = tone.label,
            statusMessage = status
        )
    }

    fun downloadOfflineVoicePack(cfg: KruzoConfig) {
        if (voicePackState.value.isDownloading) return
        val gender = cfg.voiceGender
        val voiceType = VoiceType.fromGeminiName(cfg.geminiVoiceName, gender)
            .let { if (it.gender == gender) it else VoiceType.fromGeminiName(gender.defaultGeminiVoice, gender) }
        val voiceName = resolveStudioVoiceName(gender, voiceType.geminiName)
        val tone = cfg.voiceTone
        val warmth = cfg.voiceWarmth.coerceIn(0f, 1f)
        val styleTag = styleTagFor(tone, warmth)
        val phrases = buildOfflineVoicePackPhrases(cfg.userName, voiceName, tone)

        val geminiKey = cfg.apiKeys[AiProvider.GEMINI]?.trim().orEmpty()
        if (geminiKey.isBlank()) {
            voicePackState.value = VoicePackState(
                isDownloading = false,
                cachedCount = phrases.count {
                    val f = studioCacheFile(voiceName, humanizeForSpeech(it), styleTag)
                    f.exists() && f.length() > 100L
                },
                totalCount = phrases.size,
                voiceName = voiceName,
                toneLabel = tone.label,
                statusMessage = "Add a Gemini API key in Settings → API & Voice Setup to download real $voiceName clips."
            )
            return
        }
        if (cfg.forceOfflineMode || !isOnline()) {
            voicePackState.value = VoicePackState(
                isDownloading = false,
                cachedCount = phrases.count {
                    val f = studioCacheFile(voiceName, humanizeForSpeech(it), styleTag)
                    f.exists() && f.length() > 100L
                },
                totalCount = phrases.size,
                voiceName = voiceName,
                toneLabel = tone.label,
                statusMessage = "Go online first (turn off Force Offline if enabled) to download $voiceName clips."
            )
            return
        }

        voicePackJob?.cancel()
        voicePackJob = ttsScope.launch {
            var cached = 0
            var failed = 0
            phrases.forEachIndexed { idx, rawPhrase ->
                if (!isActive) return@launch
                val spoken = humanizeForSpeech(rawPhrase)
                val file = studioCacheFile(voiceName, spoken, styleTag)
                if (file.exists() && file.length() > 100L) {
                    cached++
                } else {
                    voicePackState.value = VoicePackState(
                        isDownloading = true,
                        cachedCount = cached,
                        totalCount = phrases.size,
                        voiceName = voiceName,
                        toneLabel = tone.label,
                        statusMessage = "Saving clip ${idx + 1} of ${phrases.size} for $voiceName..."
                    )
                    val pcm = fetchGeminiStudioTtsPcm(
                        apiKey = geminiKey,
                        voiceName = voiceName,
                        text = spoken,
                        tone = tone,
                        warmth = warmth
                    )
                    if (pcm != null && pcm.isNotEmpty()) {
                        runCatching { file.writeBytes(pcm) }
                        cached++
                    } else {
                        failed++
                    }
                }
                voicePackState.value = VoicePackState(
                    isDownloading = true,
                    cachedCount = cached,
                    totalCount = phrases.size,
                    voiceName = voiceName,
                    toneLabel = tone.label,
                    statusMessage = "Saved $cached of ${phrases.size} $voiceName clips..."
                )
            }
            trimStudioCacheIfNeeded()
            val finalStatus = when {
                cached >= phrases.size -> "All ${phrases.size} $voiceName clips ready offline!"
                failed > 0 && cached > 0 -> "Saved $cached of ${phrases.size} clips ($failed failed — tap again to retry)."
                else -> "Couldn't download clips. Check your Gemini key and connection."
            }
            voicePackState.value = VoicePackState(
                isDownloading = false,
                cachedCount = cached,
                totalCount = phrases.size,
                voiceName = voiceName,
                toneLabel = tone.label,
                statusMessage = finalStatus
            )
        }
    }

    fun cancelVoicePackDownload() {
        voicePackJob?.cancel()
        voicePackJob = null
        val current = voicePackState.value
        voicePackState.value = current.copy(
            isDownloading = false,
            statusMessage = "Paused at ${current.cachedCount} of ${current.totalCount} clips."
        )
    }

    private fun trimStudioCacheIfNeeded(maxBytes: Long = 36L * 1024L * 1024L) {
        val files = studioCacheDir.listFiles()?.toList().orEmpty()
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return
        files.sortedBy { it.lastModified() }.forEach { f ->
            if (total <= maxBytes) return
            total -= f.length()
            runCatching { f.delete() }
        }
    }

    private fun fetchGeminiStudioTtsPcm(
        apiKey: String,
        voiceName: String,
        text: String,
        tone: VoiceTone = VoiceTone.PHONE_CALL,
        warmth: Float = 0.65f
    ): ByteArray? {
        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=${URLEncoder.encode(apiKey, "UTF-8")}"
        val warmthCue = when {
            warmth >= 0.72f -> "rich, warm, slightly lower resonance"
            warmth <= 0.30f -> "bright, crisp, light clarity"
            else -> "balanced, natural warmth"
        }
        val styledPrompt =
            "Say this like a ${tone.ttsCue}, with $warmthCue. Use short pauses and never sound formal or like a news reader. Do not read out symbols: $text"
        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", styledPrompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName)
                            )
                        )
                    )
                }
            )
        }
        return runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                val root = JSONObject(raw)
                val b64 = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optJSONObject("inlineData")
                    ?.optString("data")
                    .orEmpty()
                if (b64.isBlank()) null else Base64.decode(b64, Base64.DEFAULT)
            }
        }.getOrNull()
    }

    private fun playCachedPcmFile(file: File, voiceName: String) {
        studioJob = ttsScope.launch {
            val pcm = runCatching { file.readBytes() }.getOrNull()
            if (pcm != null && pcm.isNotEmpty()) {
                runCatching { file.setLastModified(System.currentTimeMillis()) }
                playPcmBytes(pcm)
            } else {
                mainHandler.post {
                    activeVoiceLabel.value = "Offline fallback • $voiceName style"
                }
            }
        }
    }

    private fun playPcmBytes(pcm: ByteArray) {
        val sampleRate = 24000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                AudioAttributes.USAGE_ASSISTANT
                            } else {
                                AudioAttributes.USAGE_MEDIA
                            }
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        studioTrack = track
        isSpeaking.value = true
        try {
            track.play()
            var offset = 0
            val chunkSize = 4096
            while (offset < pcm.size && studioTrack === track) {
                val len = minOf(chunkSize, pcm.size - offset)
                track.write(pcm, offset, len)
                audioLevel.value = computePcmLevel(pcm.copyOfRange(offset, offset + len), len)
                offset += len
            }
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
            if (studioTrack === track) {
                studioTrack = null
                isSpeaking.value = false
                audioLevel.value = 0f
            }
        }
    }

    private fun speakWithLocalNeuralTts(
        spokenText: String,
        gender: VoiceGender,
        studioVoiceName: String
    ) {
        if (!ttsReady) return
        val chunks = splitIntoNaturalChunks(spokenText)
        if (chunks.isEmpty()) return

        selectBestTtsVoice(gender, currentVoiceLocale)
        if (!activeVoiceIsNeural.value) {
            activeVoiceLabel.value = "Offline $studioVoiceName style (${gender.label})"
        }
        val baseRate = naturalRateFor(currentTtsRate)
        val basePitch = effectivePitchFor(gender, currentTtsPitch, selectedVoiceMatchesGender)
        val ts = System.currentTimeMillis()
        lastUtteranceId = "k_${ts}_${chunks.lastIndex}"

        chunks.forEachIndexed { index, chunk ->
            val utteranceId = "k_${ts}_$index"
            val trimmed = chunk.trimEnd()
            val isQuestion = trimmed.endsWith("?")
            val isExclamation = trimmed.endsWith("!")
            val isClausePause = trimmed.endsWith(",") || trimmed.endsWith(";") || trimmed.endsWith(":")
            // Subtle human pitch contour so replies never sound flat like a news reader
            val cadenceWave = when {
                index == 0 -> 0.015f
                index % 3 == 1 -> -0.015f
                index % 3 == 2 -> 0.01f
                else -> 0f
            }
            val sentencePitch = when {
                isQuestion -> (basePitch + 0.04f).coerceAtMost(1.22f)
                isExclamation -> (basePitch + 0.025f).coerceAtMost(1.20f)
                isClausePause -> (basePitch + 0.01f + cadenceWave).coerceIn(0.84f, 1.18f)
                else -> (basePitch + cadenceWave).coerceIn(0.84f, 1.18f)
            }
            val sentenceRate = when {
                trimmed.length > 85 -> (baseRate * 0.96f).coerceAtLeast(0.68f)
                trimmed.length < 22 -> (baseRate * 1.03f).coerceAtMost(1.38f)
                else -> baseRate
            }
            tts?.setSpeechRate(sentenceRate)
            tts?.setPitch(sentencePitch)
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(chunk, queueMode, null, utteranceId)

            if (index < chunks.lastIndex) {
                val pauseMult = computePauseMultiplier(currentVoiceWarmth, currentVoiceTone)
                val basePauseMs = when {
                    isQuestion || isExclamation -> 270L
                    trimmed.endsWith(".") -> 230L
                    isClausePause -> 140L
                    else -> 160L
                }
                val pauseMs = (basePauseMs * pauseMult).toLong().coerceIn(100L, 460L)
                tts?.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, "p_${ts}_$index")
            }
        }
    }

    fun stopSpeaking() {
        lastUtteranceId = ""
        studioJob?.cancel()
        studioJob = null
        val track = studioTrack
        studioTrack = null
        runCatching { track?.stop() }
        runCatching { track?.release() }
        val mp = workerPlayer
        workerPlayer = null
        runCatching { mp?.stop() }
        runCatching { mp?.release() }
        val tempFile = workerAudioFile
        workerAudioFile = null
        runCatching { tempFile?.delete() }
        tts?.stop()
        isSpeaking.value = false
        audioLevel.value = 0f
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun listen(
        speechLocaleTag: String = "en-IN",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            if (!hasMicPermission()) {
                onError("Microphone permission is required for voice commands.")
                return@post
            }
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Speech recognition is not available on this device.")
                return@post
            }
            runCatching { recognizer?.destroy() }
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(b: Bundle?) {
                        isListening.value = true
                        audioLevel.value = 0.25f
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        audioLevel.value = normalized
                    }

                    override fun onBufferReceived(b: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListening.value = false
                        audioLevel.value = 0f
                    }

                    override fun onError(e: Int) {
                        isListening.value = false
                        audioLevel.value = 0f
                        val msg = when (e) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb and try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the orb when ready."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech service offline. You can type commands instead."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission denied."
                            else -> "Voice input paused. Tap the orb again."
                        }
                        onError(msg)
                    }

                    override fun onResults(r: Bundle?) {
                        isListening.value = false
                        audioLevel.value = 0f
                        val spoken = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                        if (!spoken.isNullOrEmpty()) onResult(spoken)
                    }

                    override fun onPartialResults(b: Bundle?) {}
                    override fun onEvent(t: Int, b: Bundle?) {}
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching { recognizer?.startListening(intent) }
                .onFailure {
                    isListening.value = false
                    onError("Unable to start voice recognizer.")
                }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            isListening.value = false
            audioLevel.value = 0f
        }
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun askStreaming(
        prompt: String,
        cfg: KruzoConfig,
        history: List<ChatMessage> = emptyList(),
        saveUserMessage: Boolean = true,
        onPartial: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return@withContext ""
        if (saveUserMessage) store.addMessage(true, trimmed, "YOU")

        isThinking.value = true
        try {
            val activeKey = cfg.activeApiKey
            val offlineOnly = cfg.forceOfflineMode || !isOnline() || activeKey.isBlank()
            val local = handleOfflineTask(trimmed, fallback = offlineOnly, userName = cfg.userName)
            if (local != null) {
                store.addMessage(false, local, "OFFLINE")
                onPartial(local)
                return@withContext local
            }

            val reply = try {
                if (cfg.streamingEnabled) {
                    if (cfg.provider == AiProvider.GEMINI) {
                        streamGemini(trimmed, cfg, history, onPartial)
                    } else {
                        streamOpenAiCompat(trimmed, cfg, history, onPartial)
                    }
                } else {
                    val text = if (cfg.provider == AiProvider.GEMINI) {
                        callGemini(trimmed, cfg, history)
                    } else {
                        callOpenAiCompat(trimmed, cfg, history)
                    }
                    onPartial(text)
                    text
                }
            } catch (e: Exception) {
                val fallback = handleOfflineTask(trimmed, fallback = true, userName = cfg.userName)
                    ?: "Connection issue: ${e.localizedMessage ?: "Please check your network and API key."}"
                onPartial(fallback)
                fallback
            }
            store.addMessage(false, reply, cfg.provider.shortName.uppercase())
            reply
        } finally {
            isThinking.value = false
        }
    }

    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        model: String,
        customEndpoint: String
    ): ConnectionTestState = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext ConnectionTestState.Error("Paste an API key first.")
        }
        if (provider == AiProvider.CUSTOM && !isValidHttpsUrl(customEndpoint)) {
            return@withContext ConnectionTestState.Error("Enter a valid https:// endpoint URL.")
        }
        if (!isOnline()) {
            return@withContext ConnectionTestState.Error("No internet connection detected.")
        }

        val resolvedModel = model.trim().ifEmpty { provider.defaultModel }
        val startMs = System.currentTimeMillis()
        try {
            if (provider == AiProvider.GEMINI) {
                val encodedModel = URLEncoder.encode(resolvedModel, "UTF-8")
                val encodedKey = URLEncoder.encode(trimmedKey, "UTF-8")
                val url = "${provider.baseUrl}/models/$encodedModel:generateContent?key=$encodedKey"
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", "Reply with OK"))
                        )
                    )
                )
                val req = Request.Builder()
                    .url(url)
                    .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                client.newCall(req).execute().use { r ->
                    val raw = r.body?.string().orEmpty()
                    val elapsed = System.currentTimeMillis() - startMs
                    if (!r.isSuccessful) {
                        return@withContext ConnectionTestState.Error(parseApiError(raw, r.code))
                    }
                    return@withContext ConnectionTestState.Success(
                        latencyMs = elapsed,
                        detail = "$resolvedModel ready"
                    )
                }
            } else {
                val url = if (provider == AiProvider.CUSTOM) customEndpoint.trim() else provider.baseUrl
                val body = JSONObject()
                    .put("model", resolvedModel)
                    .put("max_tokens", 8)
                    .put(
                        "messages",
                        JSONArray().put(
                            JSONObject().put("role", "user").put("content", "Reply with OK")
                        )
                    )
                val reqBuilder = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $trimmedKey")
                    .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                if (provider == AiProvider.OPENROUTER) {
                    reqBuilder.addHeader("HTTP-Referer", "https://kruzo.ai")
                    reqBuilder.addHeader("X-Title", "Kruzo AI")
                }
                client.newCall(reqBuilder.build()).execute().use { r ->
                    val raw = r.body?.string().orEmpty()
                    val elapsed = System.currentTimeMillis() - startMs
                    if (!r.isSuccessful) {
                        return@withContext ConnectionTestState.Error(parseApiError(raw, r.code))
                    }
                    return@withContext ConnectionTestState.Success(
                        latencyMs = elapsed,
                        detail = "$resolvedModel ready"
                    )
                }
            }
        } catch (e: Exception) {
            ConnectionTestState.Error(e.localizedMessage ?: "Connection failed.")
        }
    }

    suspend fun describeImage(
        bitmap: Bitmap,
        cfg: KruzoConfig,
        question: String = "Is question ka step-by-step Hinglish mein clear solution do: pehle Given, phir Formula, phir Steps, aur last mein Final Answer.",
        lowDataMode: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val key = cfg.activeApiKey
        if (key.isBlank()) {
            return@withContext "Add an API key in Settings → API & Voice Setup to use Photo Doubt-Solver, or use Read Text / Objects offline."
        }
        if (!isOnline()) {
            return@withContext "You are offline. Switch to Read Text or Objects for instant on-device scanning."
        }
        if (!cfg.provider.supportsVision) {
            return@withContext "${cfg.provider.shortName} text models don't support Vision. Switch to Gemini or OpenAI for Photo Doubt-Solver."
        }
        val targetW = if (lowDataMode) 480 else 720
        val jpegQuality = if (lowDataMode) 68 else 82
        val ratio = bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1).toFloat()
        val small = Bitmap.createScaledBitmap(bitmap, targetW, (targetW * ratio).toInt().coerceAtLeast(1), true)
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (small !== bitmap) small.recycle()

        val promptText = question.trim().ifBlank { "Describe what you see concisely and helpfully." }

        try {
            if (cfg.provider == AiProvider.GEMINI) {
                val encodedModel = URLEncoder.encode(cfg.activeModel, "UTF-8")
                val encodedKey = URLEncoder.encode(key, "UTF-8")
                val url = "${cfg.provider.baseUrl}/models/$encodedModel:generateContent?key=$encodedKey"
                val parts = JSONArray()
                    .put(JSONObject().put("text", promptText))
                    .put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject().put("mimeType", "image/jpeg").put("data", b64)
                        )
                    )
                val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                client.newCall(
                    Request.Builder().url(url).post(body.toString().toRequestBody(JSON_MEDIA_TYPE)).build()
                ).execute().use { r ->
                    val raw = r.body?.string().orEmpty()
                    if (!r.isSuccessful) return@withContext parseApiError(raw, r.code)
                    JSONObject(raw)
                        .optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.ifBlank { "No description returned." } ?: "No description returned."
                }
            } else {
                val url = if (cfg.provider == AiProvider.CUSTOM) cfg.customEndpoint.trim() else cfg.provider.baseUrl
                if (cfg.provider == AiProvider.CUSTOM && !isValidHttpsUrl(url)) {
                    return@withContext "Invalid custom endpoint URL. Use https://"
                }
                val contentArr = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", promptText))
                    .put(
                        JSONObject().put("type", "image_url").put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$b64")
                        )
                    )
                val body = JSONObject()
                    .put("model", cfg.activeModel)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                val reqBuilder = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $key")
                    .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                if (cfg.provider == AiProvider.OPENROUTER) {
                    reqBuilder.addHeader("HTTP-Referer", "https://kruzo.ai")
                    reqBuilder.addHeader("X-Title", "Kruzo AI")
                }
                client.newCall(reqBuilder.build()).execute().use { r ->
                    val raw = r.body?.string().orEmpty()
                    if (!r.isSuccessful) return@withContext parseApiError(raw, r.code)
                    JSONObject(raw)
                        .optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        ?.ifBlank { "No description returned." } ?: "No description returned."
                }
            }
        } catch (e: Exception) {
            "Vision error: ${e.localizedMessage ?: "Unable to analyze image."}"
        }
    }

    suspend fun askWithImage(
        bitmap: Bitmap,
        question: String,
        cfg: KruzoConfig,
        lowDataMode: Boolean = false
    ): String {
        val cleanedQ = question.trim().ifBlank {
            "Is question ka step-by-step Hinglish mein clear solution do: Given, Formula, Steps aur Final Answer."
        }
        store.addMessage(true, "📷 $cleanedQ", "DOUBT")
        isThinking.value = true
        return try {
            val reply = describeImage(bitmap, cfg, cleanedQ, lowDataMode = lowDataMode)
            store.addMessage(false, reply, "${cfg.provider.shortName.uppercase()} DOUBT")
            reply
        } finally {
            isThinking.value = false
        }
    }

    suspend fun buildDailyBriefText(userName: String): String {
        val nowTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val nowDate = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = if (bm.isCharging) "charging" else "on battery"
        val notesCount = store.getNotes().size
        val stats = store.getFocusStats()
        val goals = store.getGoals()
        val activeGoals = goals.filter { !it.isCompleted }
        val habits = store.getHabits()
        val today = todayIsoDate()
        val habitsDoneToday = habits.count { it.isDoneOn(today) }
        val nextStep = activeGoals.firstNotNullOfOrNull { g -> g.nextMilestone?.let { "${it.title} (${g.title})" } }
        val base = "Good day, $userName. It is $nowTime on $nowDate. Battery is at $pct% ($charging). " +
            "You have ${activeGoals.size} active goals, $habitsDoneToday of ${habits.size} habits done today, " +
            "$notesCount offline notes, and ${stats.completedSessions} focus sessions (${stats.totalMinutes} min)."
        return if (nextStep != null) "$base Next best action: $nextStep." else base
    }

    suspend fun generateGoalBreakdown(
        goalTitle: String,
        category: GoalCategory,
        cfg: KruzoConfig
    ): List<GoalMilestone> = withContext(Dispatchers.IO) {
        val key = cfg.activeApiKey
        if (cfg.forceOfflineMode || !isOnline() || key.isBlank()) {
            return@withContext offlineGoalBreakdown(goalTitle, category)
        }
        val prompt = "Break down this ${category.label} goal into exactly 5 concrete, short, actionable milestones (each under 12 words). " +
            "Output ONLY the 5 numbered lines, no intro or outro.\nGoal: $goalTitle"
        return@withContext runCatching {
            val raw = if (cfg.provider == AiProvider.GEMINI) {
                callGemini(prompt, cfg, emptyList())
            } else {
                callOpenAiCompat(prompt, cfg, emptyList())
            }
            val parsed = parseGoalMilestonesFromText(raw)
            if (parsed.size >= 2) parsed else offlineGoalBreakdown(goalTitle, category)
        }.getOrElse {
            offlineGoalBreakdown(goalTitle, category)
        }
    }

    private suspend fun handleOfflineTask(raw: String, fallback: Boolean, userName: String = "Commander"): String? {
        val p = raw.trim().lowercase(Locale.getDefault())

        if ("flashlight" in p || "torch" in p) {
            val on = "on" in p || "start" in p || "enable" in p
            val off = "off" in p || "stop" in p || "disable" in p
            if (on || off) return toggleTorch(on)
        }
        if ("alarm" in p && ("set" in p || "for" in p || "at" in p)) return setAlarm(p)
        if ("timer" in p) return setTimer(p)
        if (p.startsWith("save note ") || p.startsWith("remember ")) {
            val note = raw.replace(Regex("^(save note|remember)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (note.isNotEmpty()) {
                store.saveNote(note)
                return "Saved offline note: $note"
            }
        }
        if ("read my notes" in p || "show my notes" in p || "my notes" == p) {
            val notes = store.getNotes()
            return if (notes.isEmpty()) "No saved notes yet."
            else "Your notes: " + notes.joinToString(". ") { it.text }
        }
        if ("clear notes" in p) {
            store.clearNotes()
            return "Cleared all offline notes."
        }
        if ("battery" in p) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val status = if (bm.isCharging) "and charging" else "on battery"
            return "Battery is at $pct% $status."
        }
        if ("volume" in p || p == "mute") {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            return when {
                "mute" in p -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                    "Media muted."
                }
                "up" in p || "raise" in p || "increase" in p -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    "Volume raised."
                }
                "down" in p || "lower" in p || "decrease" in p -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    "Volume lowered."
                }
                else -> "Say volume up, volume down, or mute."
            }
        }
        if ("time" in p && p.length < 28) {
            return "It is ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())}."
        }
        if ("date" in p && p.length < 28) {
            return "Today is ${SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(Date())}."
        }
        if ("wifi" in p || "wi-fi" in p) {
            return safeStartActivity(Intent(Settings.ACTION_WIFI_SETTINGS), "Opening Wi-Fi settings.")
        }
        if ("bluetooth" in p) {
            return safeStartActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Opening Bluetooth settings.")
        }
        if (p.startsWith("call ") || p.startsWith("dial ")) {
            val num = p.replace(Regex("[^0-9+*#]"), "")
            if (num.length >= 3) {
                return safeStartActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")), "Dialing $num.")
            }
        }
        if (p.startsWith("open ")) {
            launchApp(p.removePrefix("open ").trim())?.let { return it }
        }
        if ("daily brief" in p || "my brief" in p || "morning brief" in p) {
            return buildDailyBriefText(userName)
        }
        if ("flip a coin" in p || "coin flip" in p || "toss a coin" in p) {
            return if (Random.nextBoolean()) "Heads!" else "Tails!"
        }
        if ("roll a dice" in p || "roll dice" in p || "roll a die" in p) {
            return "You rolled a ${Random.nextInt(1, 7)}."
        }
        Regex("random number(?: between)?\\s+(\\d+)\\s+(?:and|to)\\s+(\\d+)").find(p)?.let {
            val a = it.groupValues[1].toIntOrNull() ?: 1
            val b = it.groupValues[2].toIntOrNull() ?: 100
            val lo = minOf(a, b)
            val hi = maxOf(a, b)
            return "Random number: ${Random.nextInt(lo, hi + 1)}."
        }
        OfflineSmartTools.convertUnit(raw)?.let { return it }
        OfflineSmartTools.calculateTip(raw)?.let { return it }
        OfflineSmartTools.countWords(raw)?.let { return it }
        calcMath(p)?.let { return it }
        // Built-in offline day-to-day Q&A brain (works without internet & without API key!)
        KruzoOfflineBrain.answer(raw, userName)?.let { return it }

        return if (fallback) {
            if (p in setOf("hi", "hello", "hey", "hey kruzo", "namaste", "hii")) {
                OFFLINE_GREETING_REPLY
            } else {
                LIVE_SESSION_FALLBACK_REPLY
            }
        } else {
            null
        }
    }

    private fun safeStartActivity(intent: Intent, successMessage: String): String {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                successMessage
            } else {
                "No app available to handle that action."
            }
        }.getOrElse { "Could not open that system screen." }
    }

    private fun toggleTorch(on: Boolean): String = try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "No flashlight found on this device."
        cm.setTorchMode(id, on)
        if (on) "Flashlight turned on." else "Flashlight turned off."
    } catch (_: Exception) {
        "Flashlight unavailable right now."
    }

    private fun setAlarm(p: String): String {
        val m = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(p)
            ?: return "Try saying: Set alarm for 6:30 AM."
        var h = m.groupValues[1].toIntOrNull() ?: return "Invalid alarm hour."
        val min = (m.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        when (m.groupValues[3]) {
            "pm" -> if (h < 12) h += 12
            "am" -> if (h == 12) h = 0
        }
        h = h.coerceIn(0, 23)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, min)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Kruzo Alarm")
        }
        return safeStartActivity(intent, "Setting alarm for ${String.format(Locale.US, "%02d:%02d", h, min)}.")
    }

    private fun setTimer(p: String): String {
        val m = Regex("(\\d+)\\s*(sec|second|seconds|min|minute|minutes|hr|hour|hours)").find(p)
            ?: return "Try saying: Set timer for 5 minutes."
        val n = m.groupValues[1].toIntOrNull() ?: return "Invalid timer duration."
        val u = m.groupValues[2]
        val sec = when {
            u.startsWith("hr") || u.startsWith("hour") -> n * 3600
            u.startsWith("min") -> n * 60
            else -> n
        }
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, sec)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Kruzo Timer")
        }
        return safeStartActivity(intent, "Starting a $n $u timer.")
    }

    private fun launchApp(name: String): String? {
        if (name == "camera") {
            return safeStartActivity(Intent("android.media.action.IMAGE_CAPTURE"), "Opening Camera.")
        }
        val pm = context.packageManager
        val apps = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.getInstalledApplications(0)
        }
        val app = apps.firstOrNull {
            pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()).contains(name) &&
                pm.getLaunchIntentForPackage(it.packageName) != null
        } ?: return null
        val launch = pm.getLaunchIntentForPackage(app.packageName) ?: return null
        return safeStartActivity(launch, "Opening ${pm.getApplicationLabel(app)}.")
    }

    private fun calcMath(p: String): String? {
        Regex("(\\d+(?:\\.\\d+)?)\\s*%\\s*of\\s*(\\d+(?:\\.\\d+)?)").find(p)?.let {
            val r = (it.groupValues[1].toDouble() / 100.0) * it.groupValues[2].toDouble()
            return "Answer is ${formatNumber(r)}."
        }
        Regex("square root of\\s*(\\d+(?:\\.\\d+)?)").find(p)?.let {
            val r = sqrt(it.groupValues[1].toDouble())
            return "Square root is ${formatNumber(r)}."
        }
        val clean = p.replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)").find(clean)?.let {
            val a = it.groupValues[1].toDouble()
            val b = it.groupValues[3].toDouble()
            val r = when (it.groupValues[2]) {
                "+" -> a + b
                "-" -> a - b
                "*" -> a * b
                "/" -> if (b != 0.0) a / b else return "Cannot divide by zero."
                else -> return null
            }
            return "Equals ${formatNumber(r)}."
        }
        return null
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value)

    private fun buildGeminiPayload(prompt: String, cfg: KruzoConfig, history: List<ChatMessage>): JSONObject {
        val contents = JSONArray()
        history.takeLast(10).forEach { msg ->
            contents.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )
        return JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", cfg.resolvedSystemPrompt))
                )
            )
            .put("contents", contents)
    }

    private fun buildOpenAiPayload(
        prompt: String,
        cfg: KruzoConfig,
        history: List<ChatMessage>,
        stream: Boolean
    ): JSONObject {
        val messages = JSONArray().put(
            JSONObject()
                .put("role", "system")
                .put("content", cfg.resolvedSystemPrompt)
        )
        history.takeLast(10).forEach { msg ->
            messages.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "assistant")
                    .put("content", msg.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))
        return JSONObject()
            .put("model", cfg.activeModel)
            .put("messages", messages)
            .put("stream", stream)
    }

    private fun streamGemini(
        prompt: String,
        cfg: KruzoConfig,
        history: List<ChatMessage>,
        onPartial: (String) -> Unit
    ): String {
        val encodedModel = URLEncoder.encode(cfg.activeModel, "UTF-8")
        val encodedKey = URLEncoder.encode(cfg.activeApiKey, "UTF-8")
        val url = "${cfg.provider.baseUrl}/models/$encodedModel:streamGenerateContent?alt=sse&key=$encodedKey"
        val body = buildGeminiPayload(prompt, cfg, history)
        val req = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) {
                return parseApiError(r.body?.string().orEmpty(), r.code)
            }
            val source = r.body?.byteStream() ?: return "No reply received."
            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(source, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val chunk = runCatching {
                        JSONObject(data)
                            .optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            .orEmpty()
                    }.getOrDefault("")
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        onPartial(accumulated.toString())
                    }
                }
            }
            return accumulated.toString().ifBlank { callGemini(prompt, cfg, history) }
        }
    }

    private fun streamOpenAiCompat(
        prompt: String,
        cfg: KruzoConfig,
        history: List<ChatMessage>,
        onPartial: (String) -> Unit
    ): String {
        val url = if (cfg.provider == AiProvider.CUSTOM) cfg.customEndpoint.trim() else cfg.provider.baseUrl
        if (cfg.provider == AiProvider.CUSTOM && !isValidHttpsUrl(url)) {
            return "Please set a valid https:// custom endpoint in Settings → API & Voice Setup."
        }
        val body = buildOpenAiPayload(prompt, cfg, history, stream = true)
        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${cfg.activeApiKey}")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (cfg.provider == AiProvider.OPENROUTER) {
            reqBuilder.addHeader("HTTP-Referer", "https://kruzo.ai")
            reqBuilder.addHeader("X-Title", "Kruzo AI")
        }

        client.newCall(reqBuilder.build()).execute().use { r ->
            if (!r.isSuccessful) {
                return parseApiError(r.body?.string().orEmpty(), r.code)
            }
            val contentType = r.header("Content-Type").orEmpty()
            if (!contentType.contains("event-stream", ignoreCase = true)) {
                val raw = r.body?.string().orEmpty()
                val text = JSONObject(raw)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.ifBlank { "No reply received." } ?: "No reply received."
                onPartial(text)
                return text
            }
            val source = r.body?.byteStream() ?: return "No reply received."
            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(source, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") break
                    val chunk = runCatching {
                        JSONObject(data)
                            .optJSONArray("choices")
                            ?.optJSONObject(0)
                            ?.optJSONObject("delta")
                            ?.optString("content")
                            .orEmpty()
                    }.getOrDefault("")
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        onPartial(accumulated.toString())
                    }
                }
            }
            return accumulated.toString().ifBlank { "No reply received." }
        }
    }

    private fun callGemini(prompt: String, cfg: KruzoConfig, history: List<ChatMessage>): String {
        val encodedModel = URLEncoder.encode(cfg.activeModel, "UTF-8")
        val encodedKey = URLEncoder.encode(cfg.activeApiKey, "UTF-8")
        val url = "${cfg.provider.baseUrl}/models/$encodedModel:generateContent?key=$encodedKey"
        val json = buildGeminiPayload(prompt, cfg, history)
        val req = Request.Builder()
            .url(url)
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        client.newCall(req).execute().use { r ->
            val raw = r.body?.string().orEmpty()
            if (!r.isSuccessful) return parseApiError(raw, r.code)
            return JSONObject(raw)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.ifBlank { "No reply received." } ?: "No reply received."
        }
    }

    private fun callOpenAiCompat(prompt: String, cfg: KruzoConfig, history: List<ChatMessage>): String {
        val url = if (cfg.provider == AiProvider.CUSTOM) cfg.customEndpoint.trim() else cfg.provider.baseUrl
        if (cfg.provider == AiProvider.CUSTOM && !isValidHttpsUrl(url)) {
            return "Please set a valid https:// custom endpoint in Settings → API & Voice Setup."
        }
        val json = buildOpenAiPayload(prompt, cfg, history, stream = false)
        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${cfg.activeApiKey}")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (cfg.provider == AiProvider.OPENROUTER) {
            reqBuilder.addHeader("HTTP-Referer", "https://kruzo.ai")
            reqBuilder.addHeader("X-Title", "Kruzo AI")
        }
        client.newCall(reqBuilder.build()).execute().use { r ->
            val raw = r.body?.string().orEmpty()
            if (!r.isSuccessful) return parseApiError(raw, r.code)
            return JSONObject(raw)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.ifBlank { "No reply received." } ?: "No reply received."
        }
    }

    private fun parseApiError(rawBody: String, statusCode: Int): String {
        val extracted = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message")
                ?.ifBlank { null }
                ?: obj.optString("message").ifBlank { null }
        }.getOrNull()
        return if (!extracted.isNullOrBlank()) {
            "API ($statusCode): $extracted"
        } else {
            when (statusCode) {
                401, 403 -> "Authentication failed ($statusCode). Check your API key."
                404 -> "Model or endpoint not found (404). Verify the Model ID."
                429 -> "Rate limit reached (429). Wait a moment and try again."
                else -> "API error ($statusCode). Please verify your key and model."
            }
        }
    }

    private fun isValidHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://") && runCatching { Uri.parse(trimmed).host }.getOrNull() != null
    }

    @SuppressLint("MissingPermission")
    fun startGeminiLive(cfg: KruzoConfig, scope: CoroutineScope, onStatus: (String) -> Unit) {
        if (!hasMicPermission()) {
            onStatus("Microphone permission is needed for Gemini Live.")
            return
        }
        val key = cfg.activeApiKey
        if (key.isBlank()) {
            onStatus("Paste a Gemini API key in Settings first.")
            return
        }
        stopGeminiLive()
        stopSpeaking()

        val encodedKey = URLEncoder.encode(key, "UTF-8")
        val wsUrl = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$encodedKey"
        val outBuf = AudioTrack.getMinBufferSize(
            24000,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(24000)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(outBuf)
            .build()
            .apply { play() }

        val liveModel = cfg.geminiLiveModel.trim().let {
            if (it.startsWith("models/")) it else "models/$it"
        }

        socket = client.newWebSocket(
            Request.Builder().url(wsUrl).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    liveConnected.value = true
                    onStatus("Gemini Live active • Speak naturally")
                    val setup = JSONObject().put(
                        "setup",
                        JSONObject()
                            .put("model", liveModel)
                            .put(
                                "systemInstruction",
                                JSONObject().put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", cfg.resolvedVoiceSystemPrompt))
                                )
                            )
                            .put(
                                "generationConfig",
                                JSONObject()
                                    .put("responseModalities", JSONArray().put("AUDIO"))
                                    .put(
                                        "speechConfig",
                                        JSONObject().put(
                                            "voiceConfig",
                                            JSONObject().put(
                                                "prebuiltVoiceConfig",
                                                JSONObject().put("voiceName", cfg.geminiVoiceName)
                                            )
                                        )
                                    )
                            )
                    )
                    webSocket.send(setup.toString())

                    liveJob = scope.launch(Dispatchers.IO) {
                        val inBuf = AudioRecord.getMinBufferSize(
                            16000,
                            AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT
                        ).coerceAtLeast(3200)
                        val rec = runCatching {
                            AudioRecord(
                                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                                16000,
                                AudioFormat.CHANNEL_IN_MONO,
                                AudioFormat.ENCODING_PCM_16BIT,
                                inBuf
                            )
                        }.getOrNull()
                        if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
                            onStatus("Unable to open microphone for Live Voice.")
                            stopGeminiLive()
                            return@launch
                        }
                        recorder = rec
                        rec.startRecording()
                        isListening.value = true
                        val buf = ByteArray(2048)
                        while (isActive && liveConnected.value) {
                            val read = rec.read(buf, 0, buf.size)
                            if (read > 0) {
                                audioLevel.value = computePcmLevel(buf, read)
                                val chunk = JSONObject().put(
                                    "realtimeInput",
                                    JSONObject().put(
                                        "mediaChunks",
                                        JSONArray().put(
                                            JSONObject()
                                                .put("mimeType", "audio/pcm;rate=16000")
                                                .put("data", Base64.encodeToString(buf.copyOf(read), Base64.NO_WRAP))
                                        )
                                    )
                                )
                                webSocket.send(chunk.toString())
                            }
                        }
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching {
                        val root = JSONObject(text)
                        val errorObj = root.optJSONObject("error")
                        if (errorObj != null) {
                            onStatus("Live error: ${errorObj.optString("message", "Unknown error")}")
                            stopGeminiLive()
                            return
                        }
                        val parts = root.optJSONObject("serverContent")
                            ?.optJSONObject("modelTurn")
                            ?.optJSONArray("parts") ?: return
                        for (i in 0 until parts.length()) {
                            val b64 = parts.optJSONObject(i)
                                ?.optJSONObject("inlineData")
                                ?.optString("data") ?: continue
                            isSpeaking.value = true
                            val pcm = Base64.decode(b64, Base64.DEFAULT)
                            player?.write(pcm, 0, pcm.size)
                        }
                    }
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    stopGeminiLive()
                    if (reason.isNotBlank()) onStatus("Live ended: $reason")
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    liveConnected.value = false
                    isListening.value = false
                    isSpeaking.value = false
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    stopGeminiLive()
                    val codeInfo = response?.code?.let { " ($it)" }.orEmpty()
                    onStatus("Live disconnected$codeInfo: ${t.localizedMessage ?: "Check Gemini Live model & key."}")
                }
            }
        )
    }

    private fun computePcmLevel(buf: ByteArray, read: Int): Float {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < read) {
            val sample = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)).toShort()
            sum += sample * sample
            count++
            i += 2
        }
        if (count == 0) return 0f
        return (sqrt(sum / count) / 6000.0).toFloat().coerceIn(0f, 1f)
    }

    fun stopGeminiLive() {
        liveConnected.value = false
        isListening.value = false
        isSpeaking.value = false
        audioLevel.value = 0f
        liveJob?.cancel()
        liveJob = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { socket?.close(1000, "Done") }
        socket = null
    }

    fun release() {
        voicePackJob?.cancel()
        voicePackJob = null
        stopSpeaking()
        stopGeminiLive()
        mainHandler.post { runCatching { recognizer?.destroy() } }
        runCatching { tts?.shutdown() }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}

/**
 * Cleans markdown, emojis, URLs, and symbols into natural spoken text
 * so Android TTS reads replies smoothly like a normal human.
 */
fun humanizeForSpeech(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        // Keep visible text from markdown links [label](url) -> label
        .replace(Regex("\\[([^\\]]+)]\\(https?://[^)]+\\)"), "$1")
        // Strip remaining URLs so TTS does not spell out https slash slash
        .replace(Regex("https?://\\S+"), "")
        // Remove fenced code block markers & inline code backticks
        .replace(Regex("```[a-zA-Z0-9_-]*"), "")
        // Strip leading bullet points, numbered list prefixes, and blockquote bars
        .replace(Regex("(?m)^\\s*(?:[-*+•◦▪▸>|]+|\\d+[.)])\\s+"), "")
        // Strip markdown formatting and technical bracket/symbol characters
        .replace(Regex("[*#`~_\\\\<>\\[\\]{}]+"), "")
        // Turn parentheses into soft breathing pauses instead of reading brackets
        .replace(Regex("\\(([^)]*)\\)"), ", $1, ")
        // Replace common symbols with natural spoken words
        .replace(Regex("₹\\s*(\\d[\\d,]*)"), "$1 rupees")
        .replace(Regex("(\\d+(?:\\.\\d+)?)%"), "$1 percent")
        .replace("•", ", ")
        .replace("◦", ", ")
        .replace("▪", ", ")
        .replace("▸", ", ")
        .replace("→", ", then ")
        .replace("—", ", ")
        .replace("–", ", ")
        .replace("|", ", ")
        .replace("&", " and ")
        .replace("=", " equals ")
        .replace(Regex("\\b(\\d+)-min\\b", RegexOption.IGNORE_CASE), "$1 minute")
        .replace(Regex("\\b(\\d+)d\\b", RegexOption.IGNORE_CASE), "$1 days")
        .replace("e.g.", "for example")
        .replace("i.e.", "that's")
        // Remove emojis and pictographs that TTS reads aloud awkwardly
        .replace(Regex("[\\u2600-\\u27BF\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
        // Apply light natural contractions so speech feels relaxed and human
        .let { applyNaturalContractions(it) }
        // Preserve sentence breaks from newlines
        .replace(Regex("\\r?\\n+"), ". ")
        .replace(Regex("\\.{2,}"), ".")
        .replace(Regex(",\\s*([.?!])"), "$1")
        .replace(Regex(",\\s*,"), ",")
        .replace(Regex("\\.\\s*,\\s*"), ". ")
        .replace(Regex("\\s+"), " ")
        .replace(Regex("\\s+([,.?!])"), "$1")
        .replace(Regex("^[,\\s.]+"), "")
        .trim()
}

private fun applyNaturalContractions(text: String): String {
    val replacements = listOf(
        Regex("\\bdo not\\b", RegexOption.IGNORE_CASE) to "don't",
        Regex("\\bdoes not\\b", RegexOption.IGNORE_CASE) to "doesn't",
        Regex("\\bdid not\\b", RegexOption.IGNORE_CASE) to "didn't",
        Regex("\\bcannot\\b", RegexOption.IGNORE_CASE) to "can't",
        Regex("\\bwill not\\b", RegexOption.IGNORE_CASE) to "won't",
        Regex("\\bwould not\\b", RegexOption.IGNORE_CASE) to "wouldn't",
        Regex("\\bshould not\\b", RegexOption.IGNORE_CASE) to "shouldn't",
        Regex("\\bcould not\\b", RegexOption.IGNORE_CASE) to "couldn't",
        Regex("\\bis not\\b", RegexOption.IGNORE_CASE) to "isn't",
        Regex("\\bare not\\b", RegexOption.IGNORE_CASE) to "aren't",
        Regex("\\bwas not\\b", RegexOption.IGNORE_CASE) to "wasn't",
        Regex("\\bwere not\\b", RegexOption.IGNORE_CASE) to "weren't",
        Regex("\\bhave not\\b", RegexOption.IGNORE_CASE) to "haven't",
        Regex("\\bhas not\\b", RegexOption.IGNORE_CASE) to "hasn't",
        Regex("\\bI am\\b") to "I'm",
        Regex("\\byou are\\b", RegexOption.IGNORE_CASE) to "you're",
        Regex("\\bwe are\\b", RegexOption.IGNORE_CASE) to "we're",
        Regex("\\bthey are\\b", RegexOption.IGNORE_CASE) to "they're",
        Regex("\\bit is\\b", RegexOption.IGNORE_CASE) to "it's",
        Regex("\\bthat is\\b", RegexOption.IGNORE_CASE) to "that's",
        Regex("\\bthere is\\b", RegexOption.IGNORE_CASE) to "there's",
        Regex("\\blet us\\b", RegexOption.IGNORE_CASE) to "let's"
    )
    var out = text
    for ((pattern, replacement) in replacements) {
        out = out.replace(pattern) { match ->
            val first = match.value.firstOrNull()
            if (first != null && first.isUpperCase() && !replacement.startsWith("I'")) {
                replacement.replaceFirstChar { it.uppercaseChar() }
            } else {
                replacement
            }
        }
    }
    return out
}

/**
 * Splits spoken text into breathable sentence/clause chunks so TTS adds natural
 * phone-call pauses and gentle intonation lift on questions and exclamations.
 */
fun splitIntoNaturalChunks(cleaned: String): List<String> {
    if (cleaned.isBlank()) return emptyList()
    val rawParts = cleaned
        .split(Regex("(?<=[.!?])\\s+"))
        .flatMap { sentence ->
            val trimmed = sentence.trim()
            if (trimmed.length <= 92) {
                listOf(trimmed)
            } else {
                trimmed.split(Regex("(?<=[,;:])\\s+"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        }
        .filter { it.isNotEmpty() }

    val merged = mutableListOf<String>()
    val buf = StringBuilder()
    for (part in rawParts) {
        if (buf.isEmpty()) {
            buf.append(part)
        } else if (buf.length < 22 && part.length < 62 &&
            !buf.toString().endsWith("?") && !buf.toString().endsWith("!")
        ) {
            buf.append(' ').append(part)
        } else {
            merged.add(buf.toString())
            buf.setLength(0)
            buf.append(part)
        }
    }
    if (buf.isNotEmpty()) merged.add(buf.toString())
    return merged
}

/**
 * Deterministic SHA-256 cache key for storing synthesized Google AI Studio
 * (Fola / Bodi) audio clips locally so they play back cleanly in offline mode.
 * Versioned for natural phone-call delivery style.
 */
fun buildStudioVoiceCacheKey(
    voiceName: String,
    spokenText: String,
    styleTag: String = "phonecall_v2"
): String {
    val input = "${styleTag.trim().lowercase(Locale.US)}|${voiceName.trim().lowercase(Locale.US)}|${spokenText.trim().lowercase(Locale.US)}"
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(32)
}
