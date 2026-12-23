package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.core.MomoPreferences

class MomoAppWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_ADD_WATER) {
            MomoPreferences(context).incrementWidgetWater()
            requestRefresh(context)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        const val ACTION_WIDGET_ADD_WATER = "com.example.action.WIDGET_ADD_WATER"
        const val EXTRA_OPEN_TAB = "momo_open_tab"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val snapshot = MomoPreferences(context).load()
            val timerRunning = snapshot.widgetTimerLabel.isNotBlank()
            val title = when {
                timerRunning -> "Focusing · ${snapshot.widgetTimerLabel}"
                snapshot.widgetGentleMode -> "Gentle Day · ${snapshot.widgetDisplayName}"
                else -> "Hi, ${snapshot.widgetDisplayName}"
            }
            val subtitle = "${snapshot.widgetStreakDays}d streak · ${snapshot.widgetWaterCups}/${snapshot.widgetWaterGoal} water"
            val mascotRes = when {
                timerRunning -> R.drawable.momo_cut_focus_0
                snapshot.widgetGentleMode -> R.drawable.momo_cut_think_0
                else -> R.drawable.momo_cut_wave_0
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                300,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val focusIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_TAB, "focus")
            }
            val focusPending = PendingIntent.getActivity(
                context,
                301,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val addWaterIntent = Intent(context, MomoAppWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_ADD_WATER
            }
            val addWaterPending = PendingIntent.getBroadcast(
                context,
                302,
                addWaterIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val views = RemoteViews(context.packageName, R.layout.widget_momo).apply {
                setImageViewResource(R.id.widget_momo_image, mascotRes)
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_subtitle, subtitle)
                setTextViewText(R.id.widget_water_pill, "+1 Water")
                setTextViewText(R.id.widget_action_pill, if (timerRunning) "Timer" else "Focus")
                setOnClickPendingIntent(R.id.widget_root, openAppPending)
                setOnClickPendingIntent(R.id.widget_water_pill, addWaterPending)
                setOnClickPendingIntent(R.id.widget_action_pill, focusPending)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun requestRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, MomoAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component) ?: return
            ids.forEach { id ->
                updateAppWidget(context, manager, id)
            }
        }
    }
}
