package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.KruzoEngine
import com.example.data.KruzoStore
import com.example.data.OverlayStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class KruzoOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var store: KruzoStore
    private lateinit var engine: KruzoEngine

    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var badgeView: CompanionBubbleView? = null
    private var panelView: LinearLayout? = null
    private var talkButtonView: TextView? = null
    private var styleButtons: Map<OverlayStyle, TextView> = emptyMap()
    private var statusText: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false
    private var currentHue = 352f
    private var currentStyle = OverlayStyle.PET
    private var currentUserName = "Friend"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        store = KruzoStore(this)
        engine = KruzoEngine(this, store)
        startOrbForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        currentHue = intent?.getFloatExtra(EXTRA_ORB_HUE, currentHue) ?: currentHue
        intent?.getStringExtra(EXTRA_OVERLAY_STYLE)?.let { raw ->
            currentStyle = runCatching { OverlayStyle.valueOf(raw) }.getOrDefault(currentStyle)
        }
        intent?.getStringExtra(EXTRA_USER_NAME)?.takeIf { it.isNotBlank() }?.let {
            currentUserName = it
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (rootContainer == null) {
            attachOverlay(currentHue, currentStyle, currentUserName)
        } else {
            badgeView?.updateAppearance(currentHue, currentStyle, currentUserName)
            applyPanelAccent(currentHue)
            highlightStyleChips(currentStyle, currentHue)
            updateBadgeLayoutSize(currentStyle, currentUserName)
        }
        return START_STICKY
    }

    private fun startOrbForeground() {
        val channelId = "kruzo_orb_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.orb_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.orb_notification_title))
            .setContentText(getString(R.string.orb_notification_text))
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            stopSelf()
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun computeBadgeWidth(style: OverlayStyle, name: String): Int {
        if (style != OverlayStyle.NAME) return dp(64)
        val len = name.trim().ifBlank { "Kruzo" }.take(16).length
        return dp((86 + len * 9).coerceIn(112, 224))
    }

    private fun updateBadgeLayoutSize(style: OverlayStyle, name: String = currentUserName) {
        val view = badgeView ?: return
        val w = computeBadgeWidth(style, name)
        val h = if (style == OverlayStyle.NAME) dp(48) else dp(64)
        view.layoutParams = LinearLayout.LayoutParams(w, h)
        rootContainer?.let { v ->
            layoutParams?.let { p -> runCatching { windowManager?.updateViewLayout(v, p) } }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlay(initialHue: Float, initialStyle: OverlayStyle, userName: String) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(180)
        }
        layoutParams = params

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        val w = computeBadgeWidth(initialStyle, userName)
        val h = if (initialStyle == OverlayStyle.NAME) dp(48) else dp(64)
        val badge = CompanionBubbleView(this, initialHue, initialStyle, userName).apply {
            layoutParams = LinearLayout.LayoutParams(w, h)
        }
        badgeView = badge

        val panel = buildQuickPanel()
        panel.visibility = View.GONE
        panelView = panel

        container.addView(badge)
        container.addView(panel)

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        val tapSlop = dp(10).toFloat()

        badge.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (startX - (event.rawX - touchX).toInt()).coerceAtLeast(0)
                    params.y = (startY + (event.rawY - touchY).toInt()).coerceAtLeast(0)
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.rawX - touchX) > tapSlop || abs(event.rawY - touchY) > tapSlop
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        rootContainer = container
        runCatching { wm.addView(container, params) }
    }

    private fun buildQuickPanel(): LinearLayout {
        val accentColor = Color.HSVToColor(255, floatArrayOf(currentHue.coerceIn(0f, 360f), 0.90f, 1f))
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(Color.argb(244, 12, 13, 24))
            setStroke(dp(1), Color.argb(145, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                dp(250),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }

            val status = TextView(this@KruzoOverlayService).apply {
                text = "KRUZO AI • Quick Bubble"
                setTextColor(Color.parseColor("#F6F6FC"))
                typeface = Typeface.DEFAULT_BOLD
                textSize = 12.5f
                maxLines = 3
                setPadding(dp(2), 0, dp(2), dp(8))
            }
            statusText = status
            addView(status)

            // Live Overlay Style Picker right inside the overlay!
            val styleLabel = TextView(this@KruzoOverlayService).apply {
                text = "Bubble Style"
                setTextColor(Color.parseColor("#9A9AB8"))
                textSize = 10.5f
                setPadding(dp(2), 0, dp(2), dp(4))
            }
            addView(styleLabel)

            val styleRow = LinearLayout(this@KruzoOverlayService).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(8))
            }
            val btnMap = mutableMapOf<OverlayStyle, TextView>()
            OverlayStyle.entries.forEach { st ->
                val chip = chipButton(st.shortLabel, Color.parseColor("#1D1E30")) {
                    currentStyle = st
                    badgeView?.updateAppearance(currentHue, currentStyle, currentUserName)
                    updateBadgeLayoutSize(currentStyle, currentUserName)
                    highlightStyleChips(currentStyle, currentHue)
                    serviceScope.launch { store.setOverlayStyle(st) }
                }
                btnMap[st] = chip
                styleRow.addView(chip)
            }
            styleButtons = btnMap
            addView(styleRow)
            highlightStyleChips(currentStyle, currentHue)

            val row = LinearLayout(this@KruzoOverlayService).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val talkBtn = chipButton("Talk", accentColor) { runOverlayVoice() }
            talkButtonView = talkBtn
            row.addView(talkBtn)
            row.addView(chipButton("Chat", Color.parseColor("#25263B")) { openApp("chat") })
            row.addView(chipButton("Lens", Color.parseColor("#25263B")) { openApp("lens") })
            addView(row)

            val bottomRow = LinearLayout(this@KruzoOverlayService).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            }
            bottomRow.addView(chipButton("Open App", Color.parseColor("#181929")) { openApp("home") })
            bottomRow.addView(chipButton("Hide", Color.parseColor("#3B1924")) {
                serviceScope.launch {
                    store.setToggle("overlay", false)
                    stopSelf()
                }
            })
            addView(bottomRow)
        }
    }

    private fun highlightStyleChips(active: OverlayStyle, hue: Float) {
        val accentColor = Color.HSVToColor(255, floatArrayOf(hue.coerceIn(0f, 360f), 0.90f, 1f))
        styleButtons.forEach { (style, view) ->
            view.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(if (style == active) accentColor else Color.parseColor("#1D1E30"))
            }
        }
    }

    private fun applyPanelAccent(hue: Float) {
        val accentColor = Color.HSVToColor(255, floatArrayOf(hue.coerceIn(0f, 360f), 0.90f, 1f))
        panelView?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(Color.argb(244, 12, 13, 24))
            setStroke(
                dp(1),
                Color.argb(145, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            )
        }
        talkButtonView?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
        }
    }

    private fun chipButton(label: String, bgColor: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(bgColor)
            }
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun togglePanel() {
        isExpanded = !isExpanded
        panelView?.visibility = if (isExpanded) View.VISIBLE else View.GONE
        if (isExpanded) statusText?.text = "KRUZO AI • Tap Talk or switch style"
        rootContainer?.let { v ->
            layoutParams?.let { p -> runCatching { windowManager?.updateViewLayout(v, p) } }
        }
    }

    private fun runOverlayVoice() {
        if (!engine.hasMicPermission()) {
            statusText?.text = "Opening KRUZO AI for mic access..."
            openApp("voice")
            return
        }
        statusText?.text = "Listening..."
        engine.listen(
            onResult = { spoken ->
                statusText?.text = "Thinking..."
                serviceScope.launch {
                    val cfg = store.configFlow.first()
                    engine.applyVoiceTuning(
                        rate = cfg.ttsRate,
                        pitch = cfg.ttsPitch,
                        gender = cfg.voiceGender,
                        localeTag = "en-IN",
                        voiceName = cfg.geminiVoiceName,
                        warmth = cfg.voiceWarmth,
                        tone = cfg.voiceTone
                    )
                    val reply = engine.askStreaming(
                        prompt = spoken,
                        cfg = cfg,
                        history = emptyList(),
                        saveUserMessage = true,
                        onPartial = { partial ->
                            serviceScope.launch(Dispatchers.Main) {
                                statusText?.text = partial.take(120)
                            }
                        }
                    )
                    statusText?.text = reply.take(140)
                    engine.speak(reply, cfg)
                }
            },
            onError = { err -> statusText?.text = err }
        )
    }

    private fun openApp(action: String) {
        isExpanded = false
        panelView?.visibility = View.GONE
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_LAUNCH_ACTION, action)
        }
        runCatching { startActivity(intent) }
    }

    override fun onDestroy() {
        isRunning = false
        serviceScope.cancel()
        engine.release()
        badgeView?.stopPulse()
        rootContainer?.let { v -> runCatching { windowManager?.removeView(v) } }
        rootContainer = null
        panelView = null
        talkButtonView = null
        super.onDestroy()
    }

    private class CompanionBubbleView(
        context: android.content.Context,
        initialHue: Float,
        initialStyle: OverlayStyle,
        initialName: String
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, context.resources.displayMetrics)
        }
        private val petBitmap: Bitmap? = runCatching {
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_kruzo_pet_1797793517370, opts)
        }.getOrNull()

        private var hue = initialHue
        private var style = initialStyle
        private var userName = initialName
        private var pulse = 0.94f

        private val animator = ValueAnimator.ofFloat(0.88f, 1.0f).apply {
            duration = 1600L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                pulse = it.animatedValue as Float
                invalidate()
            }
            start()
        }

        fun updateAppearance(newHue: Float, newStyle: OverlayStyle, newName: String) {
            hue = newHue
            style = newStyle
            userName = newName.ifBlank { "Friend" }
            invalidate()
        }

        fun stopPulse() {
            animator.cancel()
        }

        override fun onDraw(canvas: Canvas) {
            val c1 = Color.HSVToColor(255, floatArrayOf(hue.coerceIn(0f, 360f), 0.90f, 1f))
            val c2 = Color.HSVToColor(210, floatArrayOf((hue + 48f) % 360f, 0.85f, 1f))

            when (style) {
                OverlayStyle.ORB -> {
                    val r = (minOf(width, height) / 2f)
                    paint.style = Paint.Style.FILL
                    paint.shader = RadialGradient(
                        r, r, r * pulse,
                        intArrayOf(c1, c2, Color.TRANSPARENT),
                        floatArrayOf(0.28f, 0.68f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(r, r, r * pulse, paint)

                    paint.shader = null
                    paint.color = Color.argb(235, 10, 10, 18)
                    canvas.drawCircle(r, r, r * 0.44f, paint)

                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 4.5f
                    paint.color = Color.WHITE
                    canvas.drawCircle(r, r, r * 0.44f, paint)

                    paint.style = Paint.Style.FILL
                    paint.color = c1
                    canvas.drawCircle(r, r, r * 0.17f * pulse, paint)
                }

                OverlayStyle.PET -> {
                    val r = minOf(width, height) / 2f
                    val innerR = r * 0.78f * (0.96f + 0.04f * pulse)
                    paint.style = Paint.Style.FILL
                    paint.shader = RadialGradient(
                        r, r, r,
                        intArrayOf(c1, c2, Color.TRANSPARENT),
                        floatArrayOf(0.55f, 0.82f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(r, r, r * pulse, paint)
                    paint.shader = null

                    val bmp = petBitmap
                    if (bmp != null) {
                        val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                        val scale = (innerR * 2f) / minOf(bmp.width, bmp.height).toFloat()
                        val matrix = Matrix().apply {
                            setScale(scale, scale)
                            postTranslate(r - bmp.width * scale / 2f, r - bmp.height * scale / 2f)
                        }
                        shader.setLocalMatrix(matrix)
                        paint.shader = shader
                        canvas.drawCircle(r, r, innerR, paint)
                        paint.shader = null
                    } else {
                        paint.color = Color.parseColor("#0B0C1E")
                        canvas.drawCircle(r, r, innerR, paint)
                    }

                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 4.5f
                    paint.color = Color.WHITE
                    canvas.drawCircle(r, r, innerR, paint)
                }

                OverlayStyle.NAME -> {
                    val rect = RectF(4f, 6f, width - 4f, height - 6f)
                    val radius = rect.height() / 2f
                    paint.shader = null
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(242, 12, 13, 28)
                    canvas.drawRoundRect(rect, radius, radius, paint)

                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 4f
                    paint.color = c1
                    canvas.drawRoundRect(rect, radius, radius, paint)

                    // Glowing dot on left side
                    val dotR = 7f * pulse
                    paint.style = Paint.Style.FILL
                    paint.color = c1
                    canvas.drawCircle(rect.left + 26f, rect.centerY(), dotR, paint)

                    val label = userName.trim().ifBlank { "Kruzo" }.take(16)
                    val textY = rect.centerY() - ((textPaint.descent() + textPaint.ascent()) / 2f)
                    canvas.drawText(label, rect.centerX() + 12f, textY, textPaint)
                }
            }
        }
    }

    companion object {
        const val EXTRA_ORB_HUE = "extra_orb_hue"
        const val EXTRA_OVERLAY_STYLE = "extra_overlay_style"
        const val EXTRA_USER_NAME = "extra_user_name"
        private const val NOTIFICATION_ID = 101

        @Volatile
        var isRunning: Boolean = false
    }
}
