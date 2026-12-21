package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.KruzoStore
import com.example.service.KruzoOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KruzoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_ORB) {
            if (!Settings.canDrawOverlays(context)) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(settingsIntent) }
                return
            }

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val store = KruzoStore(context)
                    val svc = Intent(context, KruzoOverlayService::class.java)
                    if (KruzoOverlayService.isRunning) {
                        context.stopService(svc)
                        store.setToggle("overlay", false)
                    } else {
                        val hue = store.configFlow.first().orbHue
                        svc.putExtra(KruzoOverlayService.EXTRA_ORB_HUE, hue)
                        runCatching { ContextCompat.startForegroundService(context, svc) }
                        store.setToggle("overlay", true)
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, KruzoWidgetProvider::class.java)
                    )
                    updateAllWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun updateAllWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val orbLabel = if (KruzoOverlayService.isRunning) "Orb On" else context.getString(R.string.widget_orb)
        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_kruzo)
            views.setTextViewText(R.id.widget_btn_orb, orbLabel)
            views.setOnClickPendingIntent(R.id.widget_btn_voice, launchPendingIntent(context, "voice", 10))
            views.setOnClickPendingIntent(R.id.widget_btn_chat, launchPendingIntent(context, "chat", 11))
            views.setOnClickPendingIntent(R.id.widget_btn_lens, launchPendingIntent(context, "lens", 12))
            views.setOnClickPendingIntent(R.id.widget_btn_orb, orbPendingIntent(context))
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun launchPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_LAUNCH_ACTION, action)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun orbPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, KruzoWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_ORB
        }
        return PendingIntent.getBroadcast(
            context,
            13,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        const val ACTION_TOGGLE_ORB = "com.example.widget.ACTION_TOGGLE_ORB"
    }
}
