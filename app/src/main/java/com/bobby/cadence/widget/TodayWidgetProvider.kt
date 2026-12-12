package com.bobby.cadence.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.bobby.cadence.MainActivity
import com.bobby.cadence.R
import com.bobby.cadence.data.Actions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** The small 2x2 widget: today's date on top, a card with the day's tasks below. Resizes to any size. */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = WidgetStyle.delete(context, appWidgetIds)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        val pending = goAsync()
        scope.launch {
            try { WidgetLock.mutex.withLock { render(context, appWidgetManager, intArrayOf(appWidgetId), true) } } finally { pending.finish() }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try { WidgetLock.mutex.withLock { render(context, appWidgetManager, appWidgetIds, true) } } finally { pending.finish() }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun renderAll(ctx: Context, full: Boolean = true) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(ctx, mgr, ids, full)
        }

        private suspend fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray, full: Boolean) {
            val theme = WidgetData.accent(ctx)
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val openList = PendingIntent.getActivity(
                ctx, 12,
                Intent(ctx, MainActivity::class.java).setAction(Actions.OPEN_TASKS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                flags,
            )
            val add = PendingIntent.getActivity(
                ctx, 11,
                Intent(ctx, WidgetAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                flags,
            )
            val template = PendingIntent.getActivity(
                ctx, 13,
                Intent(ctx, WidgetActionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            for (wid in ids) {
                val style = WidgetStyle.load(ctx, wid)
                val snap = WidgetData.load(ctx, style.showAll, !style.hideCompleted, style)
                val v = RemoteViews(ctx.packageName, if (WidgetBg.marked(style)) R.layout.widget_today else R.layout.widget_today_plain)
                val (wDp, hDp) = TaskWidgetService.sizeDp(ctx, wid)
                if (!full) {
                    // quick path: just the header picture, then ask the list to reload
                    v.setImageViewBitmap(R.id.wt_head_img, WidgetText.dateHeader(ctx, style, TaskWidgetService.headWidthDp(ctx, wid, if (style.showAdd) 34f else 0f), LocalDate.now(), snap.sub))
                    v.setContentDescription(R.id.wt_head_img, "Today, " + LocalDate.now().toString() + ", " + snap.sub)
                    try {
                        mgr.partiallyUpdateAppWidget(wid, v)
                        WidgetData.markDrawn(ctx, wid, snap)
                        mgr.notifyAppWidgetViewDataChanged(wid, R.id.wt_list)
                    } catch (e: Exception) {
                    }
                    continue
                }
                WidgetBg.apply(ctx, v, style, wDp, hDp, R.id.wt_bg, 24f)
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    // a tinted rounded shape instead of a big picture: far less data to send, so the widget changes at once
                    v.setImageViewResource(R.id.wt_panel, R.drawable.widget_panel_solid)
                    v.setColorStateList(R.id.wt_panel, "setImageTintList", android.content.res.ColorStateList.valueOf(style.panelArgb))
                } else {
                    v.setImageViewBitmap(
                        R.id.wt_panel,
                        WidgetText.roundedFill(ctx, wDp - 20f, (hDp - 20f - WidgetText.headerHeightDp(ctx, style) - 2f).coerceAtLeast(20f), 18f, style.panelArgb),
                    )
                }
                v.setImageViewBitmap(
                    R.id.wt_head_img,
                    WidgetText.dateHeader(ctx, style, TaskWidgetService.headWidthDp(ctx, wid, if (style.showAdd) 34f else 0f), LocalDate.now(), snap.sub),
                )
                v.setContentDescription(R.id.wt_head_img, "Today, " + LocalDate.now().toString() + ", " + snap.sub)
                v.setImageViewBitmap(R.id.wt_empty, WidgetText.message(ctx, style, "All clear", TaskWidgetService.rowWidthDp(ctx, wid)))
                v.setInt(R.id.wt_add_bg, "setColorFilter", theme.main.toArgb())
                v.setInt(R.id.wt_add_ic, "setColorFilter", theme.on.toArgb())
                v.setOnClickPendingIntent(R.id.wt_head, openList)
                v.setViewVisibility(R.id.wt_add, if (style.showAdd) android.view.View.VISIBLE else android.view.View.GONE)
                v.setOnClickPendingIntent(R.id.wt_add, add)
                val svc = Intent(ctx, TaskWidgetService::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)
                svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
                v.setRemoteAdapter(R.id.wt_list, svc)
                v.setEmptyView(R.id.wt_list, R.id.wt_empty)
                v.setPendingIntentTemplate(R.id.wt_list, template)
                try {
                    mgr.updateAppWidget(wid, v)
                    WidgetData.markDrawn(ctx, wid, snap)
                    mgr.notifyAppWidgetViewDataChanged(wid, R.id.wt_list)
                } catch (e: Exception) {
                    // e.g. a launcher that cannot take the update right now; the next refresh draws it
                }
            }
        }
    }
}
