package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "EmailOtpAuth"

sealed class OtpSendResult {
    data class Sent(val cooldownSeconds: Int = 60, val expiresInSeconds: Int = 300) : OtpSendResult()
    data class Failed(val message: String) : OtpSendResult()
}

sealed class AuthResult {
    data class SignedIn(val user: FirebaseUser) : AuthResult()
    data object Cancelled : AuthResult()
    data class Failed(val message: String) : AuthResult()
}

/**
 * Email OTP client service backed by the Cloudflare Worker + Workers KV backend.
 * Calls:
 *  - POST <baseUrl>/send-otp    with {"email": "..."}
 *  - POST <baseUrl>/verify-otp  with {"email": "...", "otp": "123456"}
 * Then signs into Firebase Auth with the returned customToken.
 *
 * Uses BuildConfig.EMAIL_OTP_BASE_URL when configured to a valid HTTPS non-cloudfunctions URL,
 * otherwise defaults to DEFAULT_EMAIL_OTP_BASE_URL.
 * Never generates, stores, logs, or fakes OTP codes or server secrets on the client device.
 */
object EmailOtpAuthHelper {
    const val DEFAULT_EMAIL_OTP_BASE_URL = "https://kruzo-otp-worker.nandkishor-palofficiall.workers.dev"

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")
    private val OTP_REGEX = Regex("^\\d{6}$")
    private val TRAILING_SLASHES_REGEX = Regex("/+$")
    private val ACCIDENTAL_ENDPOINT_REGEX =
        Regex("/(send-otp|verify-otp|sendEmailOtp|verifyEmailOtp)$", RegexOption.IGNORE_CASE)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val email = normalizeEmail(raw)
        return email.length in 5..254 && EMAIL_REGEX.matches(email)
    }

    fun isValidOtpCode(raw: String): Boolean = OTP_REGEX.matches(raw.trim())

    /** Formats e.g. "nandkishor@gmail.com" -> "na***@gmail.com" for safe UI display. */
    fun maskEmail(raw: String): String {
        val clean = normalizeEmail(raw)
        val atIdx = clean.indexOf('@')
        if (atIdx <= 0 || atIdx >= clean.lastIndex) return clean
        val local = clean.substring(0, atIdx)
        val domain = clean.substring(atIdx + 1)
        val prefix = if (local.length <= 2) local.take(1) else local.take(2)
        return "$prefix***@$domain"
    }

    /**
     * Resolves the Cloudflare Worker HTTPS base URL from [raw]:
     * - Trims whitespace, strips surrounding quotes, trailing slashes, and accidental endpoint suffixes.
     * - Falls back to [DEFAULT_EMAIL_OTP_BASE_URL] when blank, "UNCONFIGURED", legacy
     *   `cloudfunctions.net`, non-HTTPS (case-insensitive check), or containing whitespace / `?`.
     * - Note: Android enforces `usesCleartextTraffic="false"`, so `http://` safely falls back to HTTPS default.
     */
    fun resolveBaseUrl(raw: String = BuildConfig.EMAIL_OTP_BASE_URL): String {
        val cleaned = raw.trim()
            .trim('"', '\'')
            .trim()
            .replace(TRAILING_SLASHES_REGEX, "")
            .replace(ACCIDENTAL_ENDPOINT_REGEX, "")
            .replace(TRAILING_SLASHES_REGEX, "")
        if (
            cleaned.isEmpty() ||
            cleaned.equals("UNCONFIGURED", ignoreCase = true) ||
            cleaned.contains("cloudfunctions.net", ignoreCase = true) ||
            !cleaned.startsWith("https://", ignoreCase = true) ||
            cleaned.contains(' ') ||
            cleaned.contains('?')
        ) {
            return DEFAULT_EMAIL_OTP_BASE_URL
        }
        return cleaned
    }

    fun buildEndpointUrl(baseUrl: String, endpoint: String): String {
        val cleanBase = baseUrl.replace(TRAILING_SLASHES_REGEX, "")
        val cleanPath = endpoint.trimStart('/')
        return "$cleanBase/$cleanPath"
    }

    private suspend fun fetchAppCheckTokenOrNull(): String? = try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
            .takeIf { it.isNotBlank() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (BuildConfig.DEBUG) Log.w(TAG, "App Check token unavailable: ${e.javaClass.simpleName}")
        null
    }

    suspend fun sendOtp(rawEmail: String): OtpSendResult {
        val email = normalizeEmail(rawEmail)
        if (!isValidEmail(email)) {
            return OtpSendResult.Failed("Enter a valid email address.")
        }
        val baseUrl = resolveBaseUrl()
        val appCheckToken = fetchAppCheckTokenOrNull()

        return withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().put("email", email).toString()
                val reqBuilder = Request.Builder()
                    .url(buildEndpointUrl(baseUrl, "send-otp"))
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                if (!appCheckToken.isNullOrBlank()) {
                    reqBuilder.addHeader("X-Firebase-AppCheck", appCheckToken)
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyText = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyText) }.getOrNull()
                    val ok = json?.optBoolean("ok", true) ?: true
                    if (resp.isSuccessful && ok) {
                        val cooldown = json?.optInt("cooldownSeconds", 60)?.coerceIn(15, 300) ?: 60
                        val ttl = json?.optInt("expiresInSeconds", 300)?.coerceIn(60, 1800) ?: 300
                        OtpSendResult.Sent(cooldownSeconds = cooldown, expiresInSeconds = ttl)
                    } else {
                        val serverError = json?.optString("error").orEmpty().trim()
                        OtpSendResult.Failed(
                            serverError.ifBlank {
                                when (resp.code) {
                                    401 -> "App verification failed. Please update or retry."
                                    404 -> "Email OTP endpoint not found. Check your Worker URL."
                                    429 -> "Too many OTP requests. Please wait before trying again."
                                    else -> "Couldn't send OTP right now. Please try again."
                                }
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                OtpSendResult.Failed("Couldn't reach the OTP server. Check your internet and try again.")
            }
        }
    }

    suspend fun verifyOtpAndSignIn(rawEmail: String, rawCode: String): AuthResult {
        val email = normalizeEmail(rawEmail)
        val otp = rawCode.trim()
        if (!isValidEmail(email)) {
            return AuthResult.Failed("Enter a valid email address.")
        }
        if (!isValidOtpCode(otp)) {
            return AuthResult.Failed("Enter the 6-digit OTP code from your email.")
        }
        val baseUrl = resolveBaseUrl()
        val appCheckToken = fetchAppCheckTokenOrNull()

        return try {
            val customToken = withContext(Dispatchers.IO) {
                val payload = JSONObject()
                    .put("email", email)
                    .put("otp", otp)
                    .toString()
                val reqBuilder = Request.Builder()
                    .url(buildEndpointUrl(baseUrl, "verify-otp"))
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                if (!appCheckToken.isNullOrBlank()) {
                    reqBuilder.addHeader("X-Firebase-AppCheck", appCheckToken)
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyText = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyText) }.getOrNull()
                    val ok = json?.optBoolean("ok", true) ?: true
                    if (resp.isSuccessful && ok) {
                        val token = json?.optString("customToken").orEmpty().trim()
                        if (token.isBlank()) {
                            return@withContext Result.failure<String>(
                                IllegalStateException("Server didn't return a sign-in token.")
                            )
                        }
                        Result.success(token)
                    } else {
                        val serverError = json?.optString("error").orEmpty().trim()
                        Result.failure<String>(
                            IllegalStateException(
                                serverError.ifBlank {
                                    when (resp.code) {
                                        401 -> "Incorrect or expired OTP code. Please try again."
                                        404 -> "Email OTP endpoint not found. Check your Worker URL."
                                        429 -> "Too many incorrect attempts. Please request a new OTP."
                                        else -> "Verification failed. Please try again."
                                    }
                                }
                            )
                        )
                    }
                }
            }.getOrElse { err ->
                return AuthResult.Failed(err.message ?: "Verification failed. Please try again.")
            }

            val user = Firebase.auth.signInWithCustomToken(customToken).await().user
            if (user != null) {
                AuthResult.SignedIn(user)
            } else {
                AuthResult.Failed("Sign-in didn't return an account. Please try again.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AuthResult.Failed("Couldn't complete sign-in. Check your connection and try again.")
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
        }
    }
}
