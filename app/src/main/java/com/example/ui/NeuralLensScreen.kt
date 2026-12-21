package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.KruzoConfig
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch

@Composable
fun NeuralLensScreen(
    cfg: KruzoConfig,
    onSpeak: (String) -> Unit,
    onAnalyzeImage: suspend (Bitmap) -> String,
    onAskAboutScan: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val p = cfg.palette

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val capture = remember { ImageCapture.Builder().build() }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Question paper ya notes par camera rakho, aur scan mode chuno.") }
    var hasResult by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(ctx).get().unbindAll()
            }
        }
    }

    fun scan(mode: String) {
        if (!hasCameraPermission || busy) return
        busy = true
        result = "Scanning..."
        capture.takePicture(
            ContextCompat.getMainExecutor(ctx),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(img: ImageProxy) {
                    val bmp = img.toBitmap()
                    val rot = img.imageInfo.rotationDegrees
                    img.close()
                    when (mode) {
                        "OCR" -> {
                            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                                .process(InputImage.fromBitmap(bmp, rot))
                                .addOnSuccessListener { visionText ->
                                    busy = false
                                    val found = visionText.text.trim()
                                    hasResult = found.isNotEmpty()
                                    result = found.ifEmpty { "No readable text detected." }
                                    if (found.isNotEmpty()) onSpeak(found)
                                }
                                .addOnFailureListener {
                                    busy = false
                                    result = "Text scan failed. Try holding steady."
                                }
                        }
                        "OBJ" -> {
                            ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
                                .process(InputImage.fromBitmap(bmp, rot))
                                .addOnSuccessListener { list ->
                                    busy = false
                                    val found = list.take(4).joinToString(" • ") {
                                        "${it.text} ${(it.confidence * 100).toInt()}%"
                                    }
                                    hasResult = found.isNotEmpty()
                                    result = found.ifEmpty { "No objects detected." }
                                    if (found.isNotEmpty()) onSpeak(found)
                                }
                                .addOnFailureListener {
                                    busy = false
                                    result = "Object scan failed."
                                }
                        }
                        else -> {
                            scope.launch {
                                val reply = onAnalyzeImage(bmp)
                                busy = false
                                hasResult = reply.isNotBlank()
                                result = reply
                                onSpeak(reply)
                            }
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    busy = false
                    result = "Camera capture error. Please try again."
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgAmoled),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lens_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    "Neural Lens",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "OFFLINE READY",
                    color = StatusGreen,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StatusGreen.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark)
                    .border(1.5.dp, p.primary.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).apply {
                                ProcessCameraProvider.getInstance(context).let { future ->
                                    future.addListener({
                                        runCatching {
                                            val provider = future.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = surfaceProvider
                                            }
                                            provider.unbindAll()
                                            cameraRef = provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                capture
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(context))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Scanner corner reticle
                    ScannerReticle(color = p.primary)

                    // Torch toggle
                    IconButton(
                        onClick = {
                            torchOn = !torchOn
                            runCatching { cameraRef?.cameraControl?.enableTorch(torchOn) }
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .testTag("lens_torch_button")
                            .clip(CircleShape)
                            .background(BgAmoled.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.cd_torch_toggle),
                            tint = if (torchOn) p.primary else Color.White
                        )
                    }

                    if (busy) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BgAmoled.copy(alpha = 0.45f))
                        ) {
                            CircularProgressIndicator(color = p.primary)
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Camera Access Needed",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Grant camera permission to scan text, detect objects offline, or describe scenes with AI Vision.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                            modifier = Modifier.testTag("lens_grant_permission_button")
                        ) {
                            Text("Enable Camera", color = Color.White)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Result Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = result,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4
                )
                if (hasResult) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = { onSpeak(result) }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak),
                                tint = p.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(result))
                            Toast.makeText(ctx, "Scan copied", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy),
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onAskAboutScan("Solve this question step-by-step in simple Hinglish: $result") }) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Ask AI about scan",
                                tint = p.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 92.dp)
            ) {
                Button(
                    onClick = { scan("OCR") },
                    enabled = hasCameraPermission && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lens_ocr_button")
                ) {
                    Text("Read Text", fontSize = 12.sp, maxLines = 1)
                }
                Button(
                    onClick = { scan("OBJ") },
                    enabled = hasCameraPermission && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lens_obj_button")
                ) {
                    Text("Objects", fontSize = 12.sp, maxLines = 1)
                }
                Button(
                    onClick = { scan("AI") },
                    enabled = hasCameraPermission && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lens_ai_button")
                ) {
                    Text("Solve Doubt", color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ScannerReticle(color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        val len = 34.dp.toPx()
        val stroke = 3.dp.toPx()
        val w = size.width
        val h = size.height
        val c = color.copy(alpha = 0.85f)

        // Top-left
        drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
        drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
        // Top-right
        drawLine(c, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
        drawLine(c, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(c, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
        drawLine(c, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(c, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
        drawLine(c, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
    }
}
