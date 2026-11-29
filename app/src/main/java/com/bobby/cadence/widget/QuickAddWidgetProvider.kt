package com.bobby.cadence.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.bobby.cadence.R

/** A slim "Add a task" bar for the home screen: one tap opens the add sheet. */
class QuickAddWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        render(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun renderAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, QuickAddWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(ctx, mgr, ids)
        }

        private fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val theme = WidgetData.accent(ctx)
            val open = PendingIntent.getActivity(
                ctx, 4,
                Intent(ctx, WidgetAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            for (wid in ids) {
                val v = RemoteViews(ctx.packageName, R.layout.widget_quickadd)
                v.setInt(R.id.w_qa_bg, "setColorFilter", theme.main.toArgb())
                v.setInt(R.id.w_qa_ic, "setColorFilter", theme.on.toArgb())
                v.setOnClickPendingIntent(R.id.w_qa_root, open)
                mgr.updateAppWidget(wid, v)
            }
        }
    }
}
