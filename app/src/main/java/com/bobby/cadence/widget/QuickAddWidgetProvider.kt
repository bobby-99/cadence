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

/** A slim "Add a task" bar for the home screen: one tap opens the add sheet. Colour and opacity can be customized. */
class QuickAddWidgetProvider : AppWidgetProvider() {

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = WidgetStyle.delete(context, appWidgetIds)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        render(context, appWidgetManager, intArrayOf(appWidgetId))
    }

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
                val style = WidgetStyle.load(ctx, wid)
                val (wDp, hDp) = TaskWidgetService.sizeDp(ctx, wid)
                val v = RemoteViews(ctx.packageName, if (WidgetBg.marked(style)) R.layout.widget_quickadd else R.layout.widget_quickadd_plain)
                WidgetBg.apply(ctx, v, style, wDp, hDp.coerceAtMost(56f), R.id.w_qa_fill, hDp.coerceAtMost(56f) / 2f)
                v.setImageViewBitmap(R.id.w_qa_text, WidgetText.label(ctx, style, (wDp - 16f - 8f - 40f - 10f).coerceAtLeast(40f), "Add a task"))
                v.setInt(R.id.w_qa_bg, "setColorFilter", theme.main.toArgb())
                v.setInt(R.id.w_qa_ic, "setColorFilter", theme.on.toArgb())
                v.setOnClickPendingIntent(R.id.w_qa_root, open)
                mgr.updateAppWidget(wid, v)
            }
        }
    }
}
