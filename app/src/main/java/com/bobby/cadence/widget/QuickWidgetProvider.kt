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

/** Home-screen widget: today's tasks in a scrolling list, tick one off, or add one without opening the app. */
class QuickWidgetProvider : AppWidgetProvider() {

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

        /** Call whenever tasks or the accent change; refreshes every Cadence widget. */
        fun refresh(ctx: Context, full: Boolean = false) {
            scope.launch { try { refreshNow(ctx, full) } catch (e: Exception) { } }
        }

        /**
         * [full] false is the quick path for "the data changed": only the small header picture is sent and the list is told to reload,
         * so nothing big crosses to the home screen. [full] true redraws everything (background, panel, buttons), which is only
         * needed when the look, the size or the widget itself changed.
         */
        suspend fun refreshNow(ctx: Context, full: Boolean = true) {
            WidgetLock.mutex.withLock {
                val mgr = AppWidgetManager.getInstance(ctx)
                val ids = mgr.getAppWidgetIds(ComponentName(ctx, QuickWidgetProvider::class.java))
                if (ids.isNotEmpty()) render(ctx, mgr, ids, full)
                TodayWidgetProvider.renderAll(ctx, full)
                QuickAddWidgetProvider.renderAll(ctx)
                FocusWidget.renderAll(ctx)
            }
            scheduleMidnight(ctx)
        }

        /** "Today" changes at midnight: ask for one refresh just after it, so the lists roll over on time even when the app is closed. */
        fun scheduleMidnight(ctx: Context) {
            try {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                val at = java.time.LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() + 3000L
                val pi = PendingIntent.getBroadcast(
                    ctx, 77,
                    Intent(ctx, com.bobby.cadence.alarm.BootReceiver::class.java).setAction(Intent.ACTION_DATE_CHANGED),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC, at, pi)
            } catch (e: Exception) {
            }
        }

        private fun addIntent(ctx: Context, code: Int): PendingIntent = PendingIntent.getActivity(
            ctx, code,
            Intent(ctx, WidgetAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private suspend fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray, full: Boolean) {
            val theme = WidgetData.accent(ctx)
            val openList = PendingIntent.getActivity(
                ctx, 2,
                Intent(ctx, MainActivity::class.java).setAction(Actions.OPEN_TASKS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            // template for taps on list rows; the rows add the task id and what to do (see WidgetActionActivity)
            val template = PendingIntent.getActivity(
                ctx, 3,
                Intent(ctx, WidgetActionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            for (wid in ids) {
                val style = WidgetStyle.load(ctx, wid)
                val snap = WidgetData.load(ctx, style.showAll, !style.hideCompleted, style)
                val v = RemoteViews(ctx.packageName, if (WidgetBg.marked(style)) R.layout.widget_tasks else R.layout.widget_tasks_plain)
                val (wDp, hDp) = TaskWidgetService.sizeDp(ctx, wid)
                if (!full) {
                    v.setImageViewBitmap(R.id.w_head_img, WidgetText.listHeader(ctx, style, TaskWidgetService.headWidthDp(ctx, wid, if (style.showAdd) 38f else 0f), snap.heading, snap.sub))
                    v.setContentDescription(R.id.w_head_img, snap.heading + ", " + snap.sub)
                    try {
                        mgr.partiallyUpdateAppWidget(wid, v)
                        WidgetData.markDrawn(ctx, wid, snap)
                        mgr.notifyAppWidgetViewDataChanged(wid, R.id.w_list_view)
                    } catch (e: Exception) {
                    }
                    continue
                }
                WidgetBg.apply(ctx, v, style, wDp, hDp, R.id.w_bg, 24f)
                v.setImageViewBitmap(R.id.w_head_img, WidgetText.listHeader(ctx, style, TaskWidgetService.headWidthDp(ctx, wid, if (style.showAdd) 38f else 0f), snap.heading, snap.sub))
                v.setContentDescription(R.id.w_head_img, snap.heading + ", " + snap.sub)
                v.setImageViewBitmap(R.id.w_empty, WidgetText.message(ctx, style, "All clear", TaskWidgetService.rowWidthDp(ctx, wid)))
                v.setInt(R.id.w_add_bg, "setColorFilter", theme.main.toArgb())
                v.setInt(R.id.w_add_ic, "setColorFilter", theme.on.toArgb())
                v.setOnClickPendingIntent(R.id.w_head, openList)
                v.setViewVisibility(R.id.w_add, if (style.showAdd) android.view.View.VISIBLE else android.view.View.GONE)
                v.setOnClickPendingIntent(R.id.w_add, addIntent(ctx, 1))
                val svc = Intent(ctx, TaskWidgetService::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)
                svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
                v.setRemoteAdapter(R.id.w_list_view, svc)
                v.setEmptyView(R.id.w_list_view, R.id.w_empty)
                v.setPendingIntentTemplate(R.id.w_list_view, template)
                try {
                    mgr.updateAppWidget(wid, v)
                    WidgetData.markDrawn(ctx, wid, snap)
                    mgr.notifyAppWidgetViewDataChanged(wid, R.id.w_list_view)
                } catch (e: Exception) {
                    // e.g. a launcher that cannot take the update right now; the next refresh draws it
                }
            }
        }
    }
}
