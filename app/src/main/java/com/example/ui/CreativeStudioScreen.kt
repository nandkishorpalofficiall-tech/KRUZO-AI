package com.example.ui

import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.MediaGenerationResult
import com.example.ai.MediaGenerator
import com.example.data.KruzoConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * BYOK Creative Studio: generates AI images (Gemini Imagen 3 / Gemini 2.5 Flash Image / OpenAI DALL-E 3)
 * and AI videos (Gemini Veo 2) using the user's encrypted API key in API Setup.
 */
@Composable
fun CreativeStudioScreen(
    cfg: KruzoConfig,
    onOpenApiSetup: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val generator = remember(context) { MediaGenerator(context) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Image, 1 = Video
    var prompt by remember { mutableStateOf("") }
    var imageRatio by remember { mutableStateOf("1:1") }
    var videoRatio by remember { mutableStateOf("16:9") }
    var isGenerating by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var latestResult by remember { mutableStateOf<MediaGenerationResult?>(null) }

    val imageProvider = generator.availableImageProvider(cfg)
    val hasGeminiForVideo = generator.hasGeminiKey(cfg)
    val keyReady = if (selectedTab == 0) imageProvider != null else hasGeminiForVideo

    DisposableEffect(Unit) {
        onDispose { activeJob?.cancel() }
    }

    val imageRatios = listOf("1:1", "16:9", "9:16", "4:3", "3:4")
    val videoRatios = listOf("16:9", "9:16")
    val samplePrompts = if (selectedTab == 0) {
        listOf(
            "Cozy study desk at night with glowing cyan lamp, digital art",
            "Cute glowing purple robot companion on starry mountain peak",
            "Minimalist futuristic phone wallpaper with aurora waves"
        )
    } else {
        listOf(
            "Slow cinematic drone shot over glowing aurora mountains at night",
            "Friendly futuristic mascot waving in a cozy neon studio",
            "Calm ocean waves reflecting purple sunset clouds, smooth motion"
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("creative_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "AI Image & Video Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onBackground
                    )
                }

                HorizontalDivider(color = scheme.outline.copy(alpha = 0.35f))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Mode Tabs: Image / Video
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { if (!isGenerating) selectedTab = 0 },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Image Generator") },
                            modifier = Modifier.testTag("creative_tab_image")
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { if (!isGenerating) selectedTab = 1 },
                            leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Video Generator") },
                            modifier = Modifier.testTag("creative_tab_video")
                        )
                    }

                    // API Key Status Card
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (keyReady) scheme.primaryContainer.copy(alpha = 0.5f)
                                else Color(0xFFFFF3E0)
                            )
                            .border(
                                1.dp,
                                if (keyReady) scheme.primary.copy(alpha = 0.35f) else Color(0xFFFFB74D),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (keyReady) scheme.primary else Color(0xFFE65100),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    selectedTab == 0 && imageProvider != null ->
                                        "Ready using your ${imageProvider.shortName} key"
                                    selectedTab == 1 && hasGeminiForVideo ->
                                        "Ready using your Gemini key (Veo 2)"
                                    selectedTab == 0 ->
                                        "Add a Gemini or OpenAI API key to generate images"
                                    else ->
                                        "Add a Gemini API key (with Veo access) to generate videos"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (keyReady) scheme.onPrimaryContainer else Color(0xFFBF360C)
                            )
                            Text(
                                text = "Keys stay encrypted locally in Android Keystore. Billing/quotas are on your provider account.",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (keyReady) scheme.onSurfaceVariant else Color(0xFF7A4000)
                            )
                        }
                        if (!keyReady) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onOpenApiSetup,
                                modifier = Modifier.testTag("creative_open_api_button")
                            ) {
                                Text("Add Key")
                            }
                        }
                    }

                    // Prompt input
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it.take(1000) },
                        label = {
                            Text(if (selectedTab == 0) "Describe your image" else "Describe your video scene")
                        },
                        placeholder = {
                            Text(if (selectedTab == 0) "e.g. Cozy neon desk with rain outside..." else "e.g. Drone flight over glowing mountains...")
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creative_prompt_input")
                    )

                    // Quick inspiration chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        samplePrompts.forEach { idea ->
                            FilterChip(
                                selected = false,
                                onClick = { prompt = idea },
                                label = { Text(idea.take(30) + "…") }
                            )
                        }
                    }

                    // Aspect Ratio selector
                    Column {
                        Text(
                            text = "Aspect Ratio",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            val options = if (selectedTab == 0) imageRatios else videoRatios
                            val current = if (selectedTab == 0) imageRatio else videoRatio
                            options.forEach { ratio ->
                                FilterChip(
                                    selected = current == ratio,
                                    onClick = {
                                        if (selectedTab == 0) imageRatio = ratio else videoRatio = ratio
                                    },
                                    label = { Text(ratio) },
                                    modifier = Modifier.testTag("creative_ratio_$ratio")
                                )
                            }
                        }
                    }

                    // Generate / Cancel CTA
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                if (!keyReady) {
                                    onOpenApiSetup()
                                    return@Button
                                }
                                isGenerating = true
                                latestResult = null
                                statusText = if (selectedTab == 0) "Creating image..." else "Starting Veo video job..."
                                activeJob = scope.launch {
                                    val result = if (selectedTab == 0) {
                                        generator.generateImage(cfg, prompt, imageRatio)
                                    } else {
                                        generator.generateVideo(cfg, prompt, videoRatio) { msg ->
                                            statusText = msg
                                        }
                                    }
                                    latestResult = result
                                    isGenerating = false
                                    statusText = ""
                                }
                            },
                            enabled = !isGenerating && prompt.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = cfg.palette.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("creative_generate_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(statusText.ifBlank { "Generating..." }, color = Color.White)
                            } else {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.Rounded.Image else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selectedTab == 0) "Generate Image" else "Generate Video",
                                    color = Color.White
                                )
                            }
                        }
                        if (isGenerating) {
                            IconButton(
                                onClick = {
                                    activeJob?.cancel()
                                    activeJob = null
                                    isGenerating = false
                                    statusText = ""
                                },
                                modifier = Modifier.testTag("creative_cancel_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel generation")
                            }
                        }
                    }

                    // Output Preview
                    when (val res = latestResult) {
                        is MediaGenerationResult.ImageReady -> {
                            val bmp = remember(res.file.absolutePath) {
                                generator.decodePreviewBitmap(res.file)
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(scheme.surface)
                                    .border(1.dp, scheme.outline.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Generated Image • ${res.modelUsed}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary
                                )
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = res.prompt,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(320.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            generator.saveToGallery(res.file, isVideo = false).fold(
                                                onSuccess = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
                                                onFailure = { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_LONG).show() }
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("creative_save_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { generator.shareMedia(res.file, isVideo = false) }
                                        },
                                        modifier = Modifier.weight(1f).testTag("creative_share_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }

                        is MediaGenerationResult.VideoReady -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(scheme.surface)
                                    .border(1.dp, scheme.outline.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Generated Video • ${res.modelUsed}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary
                                )
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val mc = MediaController(ctx)
                                            mc.setAnchorView(this)
                                            setMediaController(mc)
                                            setVideoPath(res.file.absolutePath)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    update = { vv ->
                                        if (vv.tag != res.file.absolutePath) {
                                            vv.tag = res.file.absolutePath
                                            vv.setVideoPath(res.file.absolutePath)
                                            vv.start()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            generator.saveToGallery(res.file, isVideo = true).fold(
                                                onSuccess = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
                                                onFailure = { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_LONG).show() }
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("creative_save_video_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { generator.shareMedia(res.file, isVideo = true) }
                                        },
                                        modifier = Modifier.weight(1f).testTag("creative_share_video_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }

                        is MediaGenerationResult.Failed -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFEBEE))
                                    .padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = res.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB71C1C),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        null -> Unit
                    }

                    Text(
                        text = "AI-generated media can contain mistakes or artifacts. Do not misrepresent generated images or videos as authentic footage.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
