package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import java.io.File
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Manages user profiles, consent records, opt-in transcripts, daily AI quota (50/day),
 * problem reports, JSON data export, and full account deletion in the named Firestore DB.
 */
class UserRepository(private val appContext: Context) {

    private val db: FirebaseFirestore by lazy {
        val databaseId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to access your account data.")

    fun todayUtcKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val ref = db.collection("users").document(userId)
        val reg = ref.addSnapshotListener { snap, err ->
            if (err != null) {
                if (BuildConfig.DEBUG) Log.w("UserRepository", "observeProfile listener error: ${err.code}")
                trySend(null)
                return@addSnapshotListener
            }
            val profile = runCatching { snap?.toObject(UserProfile::class.java) }
                .onFailure {
                    if (BuildConfig.DEBUG) Log.w("UserRepository", "observeProfile parse error: ${it.javaClass.simpleName}")
                }
                .getOrNull()
            trySend(profile)
        }
        awaitClose { reg.remove() }
    }

    fun observeTodayUsage(userId: String): Flow<Long> = callbackFlow {
        val dateKey = todayUtcKey()
        val ref = db.collection("users").document(userId).collection("usage").document(dateKey)
        val reg = ref.addSnapshotListener { snap, err ->
            if (err != null) {
                if (BuildConfig.DEBUG) Log.w("UserRepository", "observeTodayUsage listener error: ${err.code}")
                trySend(0L)
                return@addSnapshotListener
            }
            val count = snap?.getLong("count") ?: 0L
            trySend(count)
        }
        awaitClose { reg.remove() }
    }

    fun observeTranscripts(userId: String): Flow<List<TranscriptItem>> = callbackFlow {
        val ref = db.collection("users")
            .document(userId)
            .collection("transcripts")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(200)
        val reg = ref.addSnapshotListener { snap, err ->
            if (err != null) {
                if (BuildConfig.DEBUG) Log.w("UserRepository", "observeTranscripts listener error: ${err.code}")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val items = snap?.documents?.mapNotNull { doc ->
                runCatching { doc.toObject(TranscriptItem::class.java) }
                    .onFailure {
                        if (BuildConfig.DEBUG) Log.w("UserRepository", "observeTranscripts parse error: ${it.javaClass.simpleName}")
                    }
                    .getOrNull()
            }.orEmpty()
            trySend(items)
        }
        awaitClose { reg.remove() }
    }

    suspend fun getProfileOnce(userId: String): UserProfile? {
        val path = "users/$userId"
        return try {
            db.collection("users").document(userId).get().await()
                .toObject(UserProfile::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
        }
    }

    suspend fun saveProfileWithConsent(
        user: FirebaseUser,
        termsAccepted: Boolean,
        voiceConsentAccepted: Boolean,
        ageConfirmed: Boolean,
        ageBracket: String,
        preferredVoice: String = "Kore",
        saveHistoryEnabled: Boolean = false
    ) {
        val uid = user.uid
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)
        val safeVoice = if (preferredVoice in CloudAssistantConstants.CLOUD_VOICES) {
            preferredVoice
        } else {
            "Kore"
        }
        val safeBracket = if (ageBracket in CloudAssistantConstants.AGE_BRACKETS) {
            ageBracket
        } else {
            "18+"
        }
        val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "User")
            .trim()
            .take(80)
            .ifBlank { "User" }
        val email = (user.email ?: "unknown@example.com").trim().take(254)
        val photo = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(1024)

        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName,
                    "email" to email,
                    "termsAccepted" to termsAccepted,
                    "voiceConsentAccepted" to voiceConsentAccepted,
                    "ageConfirmed" to ageConfirmed,
                    "ageBracket" to safeBracket,
                    "consentVersion" to CloudAssistantConstants.CONSENT_VERSION,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photo != null) updates["photoUrl"] = photo
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to photo,
                    "preferredVoice" to safeVoice,
                    "saveHistoryEnabled" to saveHistoryEnabled,
                    "termsAccepted" to termsAccepted,
                    "voiceConsentAccepted" to voiceConsentAccepted,
                    "ageConfirmed" to ageConfirmed,
                    "ageBracket" to safeBracket,
                    "consentVersion" to CloudAssistantConstants.CONSENT_VERSION,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun updatePreferredVoice(voice: String) {
        val uid = requireUserId()
        val safeVoice = if (voice in CloudAssistantConstants.CLOUD_VOICES) voice else "Kore"
        val path = "users/$uid"
        try {
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredVoice" to safeVoice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun updateSaveHistoryEnabled(enabled: Boolean) {
        val uid = requireUserId()
        val path = "users/$uid"
        try {
            db.collection("users").document(uid).update(
                mapOf(
                    "saveHistoryEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    /**
     * Stores text-only transcripts, never raw audio. Caller must only invoke when opt-in is enabled.
     */
    suspend fun addTranscriptIfOptedIn(
        role: String,
        text: String,
        voiceUsed: String? = null,
        saveHistoryEnabled: Boolean
    ) {
        if (!saveHistoryEnabled) return
        val cleaned = text.trim().take(6000)
        if (cleaned.isEmpty()) return
        val uid = requireUserId()
        val safeRole = if (role == "assistant") "assistant" else "user"
        val col = db.collection("users").document(uid).collection("transcripts")
        val path = "users/$uid/transcripts"
        val payload = mapOf(
            "userId" to uid,
            "role" to safeRole,
            "text" to cleaned,
            "voiceUsed" to voiceUsed?.take(40)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        try {
            col.add(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun clearAllTranscripts() {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("transcripts")
        val path = "users/$uid/transcripts"
        try {
            val docs = col.get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    /**
     * Atomically reserves 1 daily request slot (capped by remote dailyAiLimit, bounded 1..500).
     * Also enforced by Firestore security rules.
     */
    suspend fun consumeDailyRequestSlot(
        maxDailyLimit: Int = CloudAssistantConstants.DAILY_AI_LIMIT
    ): Result<Long> {
        val safeLimit = maxDailyLimit.coerceIn(
            RemoteConfigConstants.MIN_DAILY_LIMIT,
            RemoteConfigConstants.MAX_DAILY_LIMIT
        )
        val uid = requireUserId()
        val dateKey = todayUtcKey()
        val ref = db.collection("users").document(uid).collection("usage").document(dateKey)
        return try {
            val newCount = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val current = if (snap.exists()) (snap.getLong("count") ?: 0L) else 0L
                if (current >= safeLimit) {
                    throw DailyLimitExceededException(current, safeLimit)
                }
                val next = current + 1L
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "count" to next,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "count" to next,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                next
            }.await()
            Result.success(newCount)
        } catch (e: DailyLimitExceededException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e("UserRepository", "consumeDailyRequestSlot failed (${e.javaClass.simpleName})")
            Result.failure(e)
        }
    }

    suspend fun submitProblemReport(category: String, message: String) {
        val uid = requireUserId()
        val cleanCategory = category.trim().take(60).ifBlank { "Other" }
        val cleanMessage = message.trim().take(2000)
        require(cleanMessage.length >= 5) { "Please describe the problem in at least 5 characters." }
        val path = "problem_reports"
        val payload = mapOf(
            "userId" to uid,
            "category" to cleanCategory,
            "message" to cleanMessage,
            "appVersion" to BuildConfig.VERSION_NAME.ifBlank { "1.0" }.take(40),
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("problem_reports").add(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun exportUserDataJson(): String {
        val uid = requireUserId()
        val root = JSONObject()
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date()))

        val profileSnap = db.collection("users").document(uid).get().await()
        val profileJson = JSONObject()
        profileSnap.data?.forEach { (k, v) ->
            profileJson.put(k, if (v is Timestamp) v.toDate().toString() else v)
        }
        root.put("profile", profileJson)

        val transcriptsArray = JSONArray()
        val transcriptsSnap = db.collection("users").document(uid)
            .collection("transcripts")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .get().await()
        transcriptsSnap.documents.forEach { doc ->
            val obj = JSONObject()
            doc.data?.forEach { (k, v) ->
                obj.put(k, if (v is Timestamp) v.toDate().toString() else v)
            }
            transcriptsArray.put(obj)
        }
        root.put("transcripts", transcriptsArray)

        val usageArray = JSONArray()
        val usageSnap = db.collection("users").document(uid).collection("usage").get().await()
        usageSnap.documents.forEach { doc ->
            val obj = JSONObject()
            doc.data?.forEach { (k, v) ->
                obj.put(k, if (v is Timestamp) v.toDate().toString() else v)
            }
            usageArray.put(obj)
        }
        root.put("dailyUsage", usageArray)

        val reportsArray = JSONArray()
        val reportsSnap = db.collection("problem_reports")
            .whereEqualTo("userId", uid)
            .get().await()
        reportsSnap.documents.forEach { doc ->
            val obj = JSONObject()
            doc.data?.forEach { (k, v) ->
                obj.put(k, if (v is Timestamp) v.toDate().toString() else v)
            }
            reportsArray.put(obj)
        }
        root.put("problemReports", reportsArray)

        return root.toString(2)
    }

    /**
     * Deletes all user-owned Firestore documents (transcripts, usage, problem reports, profile)
     * and deletes the Firebase Auth account. Must run inside NonCancellable context.
     */
    suspend fun deleteAllUserDataAndAccount(context: Context): Result<Unit> =
        withContext(NonCancellable) {
            try {
                val user = Firebase.auth.currentUser
                    ?: return@withContext Result.failure(IllegalStateException("No signed-in user."))
                val uid = user.uid
                val userRef = db.collection("users").document(uid)

                // Delete transcripts subcollection
                val transcripts = userRef.collection("transcripts").get().await().documents
                transcripts.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }

                // Delete usage subcollection
                val usageDocs = userRef.collection("usage").get().await().documents
                usageDocs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }

                // Delete user's problem reports (matched with whereEqualTo("userId", uid))
                val reports = db.collection("problem_reports")
                    .whereEqualTo("userId", uid)
                    .get().await().documents
                reports.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }

                // Delete profile document
                userRef.delete().await()

                // Delete Firebase Auth user (may require recent login)
                user.delete().await()

                // Clear cached generated AI images/videos
                runCatching { File(context.cacheDir, "kruzo_media").deleteRecursively() }

                // Sign out active Firebase Auth session
                EmailOtpAuthHelper.signOut()

                Result.success(Unit)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                Log.w("UserRepository", "Account deletion requires recent email OTP sign-in", e)
                Result.failure(e)
            } catch (e: Exception) {
                Log.e("UserRepository", "Account deletion failed", e)
                Result.failure(e)
            }
        }
}

class DailyLimitExceededException(
    val usedCount: Long,
    val limit: Int = CloudAssistantConstants.DAILY_AI_LIMIT
) : Exception("Daily limit reached ($usedCount/$limit).")
