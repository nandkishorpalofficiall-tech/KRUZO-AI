package com.example.ai

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.AiProvider
import com.example.data.KruzoConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class MediaGenerationResult {
    data class ImageReady(val file: File, val modelUsed: String, val prompt: String) : MediaGenerationResult()
    data class VideoReady(val file: File, val modelUsed: String, val prompt: String) : MediaGenerationResult()
    data class Failed(val message: String, val needsApiKey: Boolean = false) : MediaGenerationResult()
}

/**
 * Generates AI images and videos strictly using the user's own BYOK API key
 * stored encrypted on-device in KruzoConfig (Android Keystore).
 * Never contains hardcoded developer keys.
 */
class MediaGenerator(private val context: Context) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun mediaCacheDir(): File = File(context.cacheDir, "kruzo_media").apply { mkdirs() }

    private fun hasInternet(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun availableImageProvider(cfg: KruzoConfig): AiProvider? = when {
        cfg.apiKeys[AiProvider.GEMINI]?.isNotBlank() == true -> AiProvider.GEMINI
        cfg.apiKeys[AiProvider.OPENAI]?.isNotBlank() == true -> AiProvider.OPENAI
        else -> null
    }

    fun hasGeminiKey(cfg: KruzoConfig): Boolean =
        cfg.apiKeys[AiProvider.GEMINI]?.isNotBlank() == true

    suspend fun generateImage(
        cfg: KruzoConfig,
        prompt: String,
        aspectRatio: String = "1:1"
    ): MediaGenerationResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext MediaGenerationResult.Failed("Describe the image you want to create first.")
        }
        if (!hasInternet()) {
            return@withContext MediaGenerationResult.Failed("No internet connection. Reconnect and try again.")
        }

        val geminiKey = cfg.apiKeys[AiProvider.GEMINI]?.trim().orEmpty()
        val openAiKey = cfg.apiKeys[AiProvider.OPENAI]?.trim().orEmpty()

        return@withContext try {
            when {
                geminiKey.isNotEmpty() -> generateImageWithGemini(geminiKey, cleanPrompt, aspectRatio)
                openAiKey.isNotEmpty() -> generateImageWithOpenAi(openAiKey, cleanPrompt, aspectRatio)
                else -> MediaGenerationResult.Failed(
                    "Add a Gemini (or OpenAI) API key in API Setup to generate images.",
                    needsApiKey = true
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediaGenerationResult.Failed(
                e.localizedMessage ?: "Image generation failed. Check your API key and quota."
            )
        }
    }

    private fun generateImageWithGemini(
        apiKey: String,
        prompt: String,
        aspectRatio: String
    ): MediaGenerationResult {
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")

        // Attempt 1: Imagen 3 predict endpoint
        val imagenUrl = "https://generativelanguage.googleapis.com/v1beta/models/imagen-3.0-generate-002:predict?key=$encodedKey"
        val imagenBody = JSONObject()
            .put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
            .put(
                "parameters",
                JSONObject()
                    .put("sampleCount", 1)
                    .put("aspectRatio", aspectRatio)
            )
        val imagenReq = Request.Builder()
            .url(imagenUrl)
            .post(imagenBody.toString().toRequestBody(jsonType))
            .build()

        client.newCall(imagenReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                val json = JSONObject(raw)
                val b64 = json.optJSONArray("predictions")
                    ?.optJSONObject(0)
                    ?.optString("bytesBase64Encoded")
                    .orEmpty()
                if (b64.isNotBlank()) {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    val file = File(mediaCacheDir(), "kruzo_img_${System.currentTimeMillis()}.png")
                    file.writeBytes(bytes)
                    return MediaGenerationResult.ImageReady(file, "imagen-3.0-generate-002", prompt)
                }
            } else if (resp.code != 404 && resp.code != 400) {
                return MediaGenerationResult.Failed(extractApiError(raw, resp.code, "Imagen 3"))
            }
        }

        // Attempt 2: Gemini 2.5 Flash Image fallback
        val flashUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent?key=$encodedKey"
        val flashBody = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "Create an image ($aspectRatio): $prompt"))
                    )
                )
            )
            .put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("IMAGE").put("TEXT"))
            )
        val flashReq = Request.Builder()
            .url(flashUrl)
            .post(flashBody.toString().toRequestBody(jsonType))
            .build()

        client.newCall(flashReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return MediaGenerationResult.Failed(extractApiError(raw, resp.code, "Gemini Image"))
            }
            val json = JSONObject(raw)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                    val b64 = inline.optString("data")
                    if (b64.isNotBlank()) {
                        val mime = inline.optString("mimeType", "image/png")
                        val ext = if (mime.contains("jpeg") || mime.contains("jpg")) "jpg" else "png"
                        val file = File(mediaCacheDir(), "kruzo_img_${System.currentTimeMillis()}.$ext")
                        file.writeBytes(Base64.decode(b64, Base64.DEFAULT))
                        return MediaGenerationResult.ImageReady(file, "gemini-2.5-flash-image", prompt)
                    }
                }
            }
            return MediaGenerationResult.Failed("The model didn't return an image. Try rephrasing your prompt.")
        }
    }

    private fun generateImageWithOpenAi(
        apiKey: String,
        prompt: String,
        aspectRatio: String
    ): MediaGenerationResult {
        val size = when (aspectRatio) {
            "16:9", "4:3" -> "1792x1024"
            "9:16", "3:4" -> "1024x1792"
            else -> "1024x1024"
        }
        val body = JSONObject()
            .put("model", "dall-e-3")
            .put("prompt", prompt)
            .put("n", 1)
            .put("size", size)
            .put("response_format", "b64_json")

        val req = Request.Builder()
            .url("https://api.openai.com/v1/images/generations")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(body.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return MediaGenerationResult.Failed(extractApiError(raw, resp.code, "OpenAI Image"))
            }
            val b64 = JSONObject(raw)
                .optJSONArray("data")
                ?.optJSONObject(0)
                ?.optString("b64_json")
                .orEmpty()
            if (b64.isBlank()) {
                return MediaGenerationResult.Failed("No image data returned by OpenAI.")
            }
            val file = File(mediaCacheDir(), "kruzo_img_${System.currentTimeMillis()}.png")
            file.writeBytes(Base64.decode(b64, Base64.DEFAULT))
            return MediaGenerationResult.ImageReady(file, "dall-e-3", prompt)
        }
    }

    suspend fun generateVideo(
        cfg: KruzoConfig,
        prompt: String,
        aspectRatio: String = "16:9",
        onProgress: (String) -> Unit
    ): MediaGenerationResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext MediaGenerationResult.Failed("Describe the video you want to create first.")
        }
        if (!hasInternet()) {
            return@withContext MediaGenerationResult.Failed("No internet connection. Reconnect and try again.")
        }
        val geminiKey = cfg.apiKeys[AiProvider.GEMINI]?.trim().orEmpty()
        if (geminiKey.isEmpty()) {
            return@withContext MediaGenerationResult.Failed(
                "Add a Gemini API key (with Veo access) in API Setup to generate videos.",
                needsApiKey = true
            )
        }

        val safeRatio = if (aspectRatio == "9:16") "9:16" else "16:9"
        val encodedKey = URLEncoder.encode(geminiKey, "UTF-8")

        return@withContext try {
            onProgress("Starting Veo video job...")
            val startUrl = "https://generativelanguage.googleapis.com/v1beta/models/veo-2.0-generate-001:predictLongRunning?key=$encodedKey"
            val body = JSONObject()
                .put("instances", JSONArray().put(JSONObject().put("prompt", cleanPrompt)))
                .put(
                    "parameters",
                    JSONObject()
                        .put("aspectRatio", safeRatio)
                        .put("sampleCount", 1)
                )

            val operationName = client.newCall(
                Request.Builder()
                    .url(startUrl)
                    .post(body.toString().toRequestBody(jsonType))
                    .build()
            ).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext MediaGenerationResult.Failed(
                        extractApiError(raw, resp.code, "Veo Video")
                    )
                }
                JSONObject(raw).optString("name")
            }

            if (operationName.isBlank()) {
                return@withContext MediaGenerationResult.Failed("Video job did not return an operation ID.")
            }

            var videoUri = ""
            for (attempt in 1..30) {
                delay(6_000L)
                onProgress("Generating video... (${attempt * 6}s)")
                val pollUrl = "https://generativelanguage.googleapis.com/v1beta/$operationName?key=$encodedKey"
                client.newCall(Request.Builder().url(pollUrl).get().build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext MediaGenerationResult.Failed(
                            extractApiError(raw, resp.code, "Veo Polling")
                        )
                    }
                    val json = JSONObject(raw)
                    if (json.optBoolean("done", false)) {
                        val errObj = json.optJSONObject("error")
                        if (errObj != null) {
                            return@withContext MediaGenerationResult.Failed(
                                errObj.optString("message", "Video generation failed.")
                            )
                        }
                        videoUri = json.optJSONObject("response")
                            ?.optJSONObject("generateVideoResponse")
                            ?.optJSONArray("generatedSamples")
                            ?.optJSONObject(0)
                            ?.optJSONObject("video")
                            ?.optString("uri")
                            .orEmpty()
                    }
                }
                if (videoUri.isNotBlank()) break
            }

            if (videoUri.isBlank()) {
                return@withContext MediaGenerationResult.Failed(
                    "Video generation timed out or returned no video URL. Please try again."
                )
            }

            onProgress("Downloading MP4 preview...")
            val dlReq = Request.Builder()
                .url(videoUri)
                .addHeader("x-goog-api-key", geminiKey)
                .get()
                .build()

            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext MediaGenerationResult.Failed(
                        "Generated video couldn't be downloaded (HTTP ${resp.code})."
                    )
                }
                val bytes = resp.body?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    return@withContext MediaGenerationResult.Failed("Downloaded video file was empty.")
                }
                val file = File(mediaCacheDir(), "kruzo_vid_${System.currentTimeMillis()}.mp4")
                file.writeBytes(bytes)
                MediaGenerationResult.VideoReady(file, "veo-2.0-generate-001", cleanPrompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediaGenerationResult.Failed(
                e.localizedMessage ?: "Video generation failed. Check your Gemini API key & Veo access."
            )
        }
    }

    fun saveToGallery(file: File, isVideo: Boolean): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            throw UnsupportedOperationException("Use the Share button to save on Android 9 or older.")
        }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(
                MediaStore.MediaColumns.MIME_TYPE,
                if (isVideo) "video/mp4" else if (file.extension == "jpg") "image/jpeg" else "image/png"
            )
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                if (isVideo) "${Environment.DIRECTORY_MOVIES}/KruzoAI"
                else "${Environment.DIRECTORY_PICTURES}/KruzoAI"
            )
        }
        val collection = if (isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Couldn't create gallery entry.")
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { it.copyTo(out) }
        } ?: throw IllegalStateException("Couldn't write media bytes.")
        if (isVideo) "Saved to Movies/KruzoAI" else "Saved to Pictures/KruzoAI"
    }

    fun shareMedia(file: File, isVideo: Boolean) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (isVideo) "video/mp4" else "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, if (isVideo) "Share AI video" else "Share AI image"))
    }

    fun decodePreviewBitmap(file: File) = runCatching {
        BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

    private fun extractApiError(raw: String, code: Int, label: String): String {
        val apiMsg = runCatching {
            JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        return when {
            code == 401 || code == 403 ->
                "$label rejected your API key or access isn't enabled (HTTP $code). $apiMsg".trim()
            code == 429 ->
                "$label quota reached or billing required (HTTP 429). $apiMsg".trim()
            apiMsg.isNotBlank() -> "$label error ($code): $apiMsg"
            else -> "$label request failed (HTTP $code)."
        }
    }
}
