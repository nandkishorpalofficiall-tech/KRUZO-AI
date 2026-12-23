package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Streams public remote configuration from /app_config/public in real time for signed-in users,
 * falls back to cached non-PII settings or safe compiled defaults when offline/loading fails,
 * and allows only the verified admin account to publish updates.
 */
class RemoteConfigRepository(private val appContext: Context) {

    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val db: FirebaseFirestore by lazy {
        val databaseId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
    }

    private val _status = MutableStateFlow<RemoteConfigStatus>(RemoteConfigStatus.Defaults)
    val status: StateFlow<RemoteConfigStatus> = _status.asStateFlow()

    fun loadCachedOrDefault(): RemoteAppConfig {
        val raw = prefs.getString(KEY_CACHED_JSON, null) ?: return RemoteAppConfig.DEFAULT
        return runCatching {
            val obj = JSONObject(raw)
            val voicesArr = obj.optJSONArray("availableVoices")
            val voices = if (voicesArr != null) {
                (0 until voicesArr.length()).mapNotNull { voicesArr.optString(it).takeIf(String::isNotBlank) }
            } else {
                CloudAssistantConstants.CLOUD_VOICES
            }
            RemoteAppConfig(
                welcomeTitle = obj.optString("welcomeTitle", RemoteAppConfig.DEFAULT.welcomeTitle),
                welcomeSubtitle = obj.optString("welcomeSubtitle", RemoteAppConfig.DEFAULT.welcomeSubtitle),
                announcementEnabled = obj.optBoolean("announcementEnabled", false),
                announcementBanner = obj.optString("announcementBanner", ""),
                termsUrl = obj.optString("termsUrl", ""),
                privacyUrl = obj.optString("privacyUrl", ""),
                availableVoices = voices,
                defaultVoice = obj.optString("defaultVoice", "Kore"),
                assistantInstructions = obj.optString(
                    "assistantInstructions",
                    CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION
                ),
                cloudAiEnabled = obj.optBoolean("cloudAiEnabled", true),
                voiceEnabled = obj.optBoolean("voiceEnabled", true),
                creativeStudioEnabled = obj.optBoolean("creativeStudioEnabled", true),
                neuralLensEnabled = obj.optBoolean("neuralLensEnabled", true),
                byokModeEnabled = obj.optBoolean("byokModeEnabled", true),
                billingEnabled = obj.optBoolean("billingEnabled", false),
                maintenanceMode = obj.optBoolean("maintenanceMode", false),
                maintenanceMessage = obj.optString(
                    "maintenanceMessage",
                    RemoteAppConfig.DEFAULT.maintenanceMessage
                ),
                minAppVersionCode = obj.optInt("minAppVersionCode", 1),
                dailyAiLimit = obj.optInt("dailyAiLimit", CloudAssistantConstants.DAILY_AI_LIMIT),
                maxPromptLength = obj.optInt("maxPromptLength", 4000)
            ).sanitized().also {
                _status.value = RemoteConfigStatus.CachedOffline
            }
        }.getOrElse {
            RemoteAppConfig.DEFAULT
        }
    }

    private fun saveCache(cfg: RemoteAppConfig) {
        val clean = cfg.sanitized()
        val obj = JSONObject().apply {
            put("welcomeTitle", clean.welcomeTitle)
            put("welcomeSubtitle", clean.welcomeSubtitle)
            put("announcementEnabled", clean.announcementEnabled)
            put("announcementBanner", clean.announcementBanner)
            put("termsUrl", clean.termsUrl)
            put("privacyUrl", clean.privacyUrl)
            put("availableVoices", JSONArray(clean.availableVoices))
            put("defaultVoice", clean.defaultVoice)
            put("assistantInstructions", clean.assistantInstructions)
            put("cloudAiEnabled", clean.cloudAiEnabled)
            put("voiceEnabled", clean.voiceEnabled)
            put("creativeStudioEnabled", clean.creativeStudioEnabled)
            put("neuralLensEnabled", clean.neuralLensEnabled)
            put("byokModeEnabled", clean.byokModeEnabled)
            put("billingEnabled", clean.billingEnabled)
            put("maintenanceMode", clean.maintenanceMode)
            put("maintenanceMessage", clean.maintenanceMessage)
            put("minAppVersionCode", clean.minAppVersionCode)
            put("dailyAiLimit", clean.dailyAiLimit)
            put("maxPromptLength", clean.maxPromptLength)
        }
        prefs.edit().putString(KEY_CACHED_JSON, obj.toString()).apply()
    }

    /**
     * Listens to /app_config/public only while a user is authenticated.
     * Always emits cached/default config immediately so UI never blocks offline.
     */
    fun observeRemoteConfig(): Flow<RemoteAppConfig> = callbackFlow {
        val fallback = loadCachedOrDefault()
        trySend(fallback)

        if (Firebase.auth.currentUser == null) {
            _status.value = if (fallback == RemoteAppConfig.DEFAULT) {
                RemoteConfigStatus.Defaults
            } else {
                RemoteConfigStatus.CachedOffline
            }
            awaitClose { }
            return@callbackFlow
        }

        val docRef = db.collection(RemoteConfigConstants.CONFIG_COLLECTION)
            .document(RemoteConfigConstants.CONFIG_DOC_ID)

        val reg = docRef.addSnapshotListener { snap, err ->
            if (err != null) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Remote config listener error: ${err.code}")
                }
                val cached = loadCachedOrDefault()
                _status.value = if (cached == RemoteAppConfig.DEFAULT) {
                    RemoteConfigStatus.Defaults
                } else {
                    RemoteConfigStatus.CachedOffline
                }
                trySend(cached)
                return@addSnapshotListener
            }

            if (snap == null || !snap.exists()) {
                _status.value = RemoteConfigStatus.Defaults
                trySend(RemoteAppConfig.DEFAULT)
                return@addSnapshotListener
            }

            val rawVoices = (snap.get("availableVoices") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
                .ifEmpty { CloudAssistantConstants.CLOUD_VOICES }

            val parsed = RemoteAppConfig(
                welcomeTitle = snap.getString("welcomeTitle") ?: RemoteAppConfig.DEFAULT.welcomeTitle,
                welcomeSubtitle = snap.getString("welcomeSubtitle") ?: RemoteAppConfig.DEFAULT.welcomeSubtitle,
                announcementEnabled = snap.getBoolean("announcementEnabled") ?: false,
                announcementBanner = snap.getString("announcementBanner").orEmpty(),
                termsUrl = snap.getString("termsUrl").orEmpty(),
                privacyUrl = snap.getString("privacyUrl").orEmpty(),
                availableVoices = rawVoices,
                defaultVoice = snap.getString("defaultVoice") ?: "Kore",
                assistantInstructions = snap.getString("assistantInstructions")
                    ?: CloudAssistantConstants.VOICE_SYSTEM_INSTRUCTION,
                cloudAiEnabled = snap.getBoolean("cloudAiEnabled") ?: true,
                voiceEnabled = snap.getBoolean("voiceEnabled") ?: true,
                creativeStudioEnabled = snap.getBoolean("creativeStudioEnabled") ?: true,
                neuralLensEnabled = snap.getBoolean("neuralLensEnabled") ?: true,
                byokModeEnabled = snap.getBoolean("byokModeEnabled") ?: true,
                billingEnabled = snap.getBoolean("billingEnabled") ?: false,
                maintenanceMode = snap.getBoolean("maintenanceMode") ?: false,
                maintenanceMessage = snap.getString("maintenanceMessage")
                    ?: RemoteAppConfig.DEFAULT.maintenanceMessage,
                minAppVersionCode = (snap.get("minAppVersionCode") as? Number)?.toInt() ?: 1,
                dailyAiLimit = (snap.get("dailyAiLimit") as? Number)?.toInt()
                    ?: CloudAssistantConstants.DAILY_AI_LIMIT,
                maxPromptLength = (snap.get("maxPromptLength") as? Number)?.toInt() ?: 4000,
                updatedAt = snap.getTimestamp("updatedAt"),
                updatedBy = snap.getString("updatedBy").orEmpty()
            ).sanitized()

            saveCache(parsed)
            _status.value = RemoteConfigStatus.Live
            trySend(parsed)
        }

        awaitClose { reg.remove() }
    }

    /**
     * Publishes updated remote settings. Firestore rules enforce verified admin email server-side.
     */
    suspend fun saveRemoteConfig(config: RemoteAppConfig): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (!RemoteConfigConstants.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Only the verified admin account can update remote settings."))
        }
        val clean = config.sanitized()
        require(RemoteConfigConstants.isSafeHttpsUrl(config.termsUrl)) {
            "Terms URL must start with https:// or be empty."
        }
        require(RemoteConfigConstants.isSafeHttpsUrl(config.privacyUrl)) {
            "Privacy URL must start with https:// or be empty."
        }
        require(config.availableVoices.any { it in CloudAssistantConstants.CLOUD_VOICES }) {
            "Select at least one available voice."
        }
        val path = "${RemoteConfigConstants.CONFIG_COLLECTION}/${RemoteConfigConstants.CONFIG_DOC_ID}"
        return try {
            val payload = clean.toFirestoreMap(user.uid).toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection(RemoteConfigConstants.CONFIG_COLLECTION)
                .document(RemoteConfigConstants.CONFIG_DOC_ID)
                .set(payload)
                .await()
            saveCache(clean)
            _status.value = RemoteConfigStatus.Live
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "saveRemoteConfig failed at $path: ${e.javaClass.simpleName}")
            }
            Result.failure(e)
        }
    }

    /** Admin-only real-time list of submitted problem reports. Enforced by Firestore rules. */
    fun observeAllProblemReportsForAdmin(): Flow<List<ProblemReport>> = callbackFlow {
        val user = Firebase.auth.currentUser
        if (!RemoteConfigConstants.isVerifiedAdmin(user)) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("problem_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "observeAllProblemReportsForAdmin error: ${err.code}")
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(ProblemReport::class.java) }.getOrNull()
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in."))
        if (!RemoteConfigConstants.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Admin access required."))
        }
        val safeStatus = if (status == "resolved") "resolved" else "open"
        return try {
            db.collection("problem_reports").document(reportId)
                .update(mapOf("status" to safeStatus))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "RemoteConfigRepo"
        private const val PREFS_NAME = "kruzo_public_remote_config"
        private const val KEY_CACHED_JSON = "cached_config_v1"
    }
}
