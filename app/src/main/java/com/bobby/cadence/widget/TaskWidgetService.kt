package com.bobby.cadence.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.compose.ui.graphics.toArgb
import com.bobby.cadence.R
import com.bobby.cadence.ui.C
import com.bobby.cadence.ui.priorityColor
import kotlinx.coroutines.runBlocking

/** Feeds the scrolling task list inside the widgets (the 4x3 list and the small 2x2 one). */
class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory =
        Factory(applicationContext, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))

    private class Factory(private val ctx: Context, private val wid: Int) : RemoteViewsService.RemoteViewsFactory {
        private var items: List<WidgetData.Item> = emptyList()
        private var style = WidgetStyle()
        private var widthDp = 200f

        override fun onCreate() {}

        override fun onDataSetChanged() {
            style = WidgetStyle.load(ctx, wid)
            widthDp = rowWidthDp(ctx, wid)
            items = try {
                val snap = runBlocking { WidgetData.load(ctx, style.showAll, !style.hideCompleted, style) }
                if (WidgetData.headerStale(ctx, wid, snap)) QuickWidgetProvider.refresh(ctx)
                snap.items
            } catch (e: Exception) {
                items
            }
        }

        override fun onDestroy() {
            items = emptyList()
        }

        override fun getCount(): Int = items.size

        // narrow widgets, and the roomy layout, put the time under the title; compact puts it beside the title when there is room
        private fun stacked() = !style.compact || widthDp < 150f

        override fun getViewAt(position: Int): RemoteViews? {
            val t = items.getOrNull(position) ?: return null
            val accent = WidgetData.accent(ctx).main.toArgb()
            val d = ctx.resources.displayMetrics.density
            val stacked = stacked()
            val v = RemoteViews(ctx.packageName, if (stacked) R.layout.widget_row else R.layout.widget_row_compact)
            // the time or count is plain text colour, not the accent: the accent can vanish on a blurred or coloured wallpaper (#28)
            val labelColor = if (t.overdue) C.Danger.toArgb() else (style.text and 0x00FFFFFF) or 0xE6000000.toInt()
            val priv = (ctx.applicationContext as? com.bobby.cadence.CadenceApp)?.prefs?.state?.value?.widgetPrivate == true
            val shown = if (priv) "Private task" else t.title
            if (t.label.isEmpty()) {
                v.setViewVisibility(R.id.w_label, android.view.View.GONE)
                v.setImageViewBitmap(R.id.w_text, WidgetText.taskTitle(ctx, style, widthDp, shown, t.done))
            } else {
                val lb = WidgetText.taskLabel(ctx, style, t.label, labelColor, if (stacked) widthDp else widthDp * 0.55f)
                v.setViewVisibility(R.id.w_label, android.view.View.VISIBLE)
                v.setImageViewBitmap(R.id.w_label, lb)
                val titleMax = if (stacked) widthDp else widthDp - lb.width / d - 8f
                v.setImageViewBitmap(R.id.w_text, WidgetText.taskTitle(ctx, style, titleMax, shown, t.done))
            }
            v.setContentDescription(R.id.w_text, listOf(shown, t.label, if (t.done) "done" else "").filter { it.isNotBlank() }.joinToString(", "))
            v.setContentDescription(R.id.w_chk, if (t.done) "Open " + shown else "Mark " + shown + " done")
            // a habit's accessible name says what a tap does
            if (t.habit) v.setContentDescription(R.id.w_chk, if (t.done) shown + " done today" else "Tick or count " + shown)
            if (t.done) {
                v.setImageViewResource(R.id.w_chk, R.drawable.widget_chk_done)
                v.setInt(R.id.w_chk, "setColorFilter", 0)
            } else {
                v.setImageViewResource(R.id.w_chk, R.drawable.widget_chk)
                // the ring takes the priority colour, a soft shade of the text colour when there is none
                v.setInt(R.id.w_chk, "setColorFilter", if (style.priorityRings && t.priority > 0) priorityColor(t.priority).toArgb() else (style.text and 0x00FFFFFF) or 0xB3000000.toInt())
            }
            val kind = if (t.habit) WidgetActionActivity.KIND_HABIT else if (t.done) WidgetActionActivity.KIND_OPEN else WidgetActionActivity.KIND_DONE
            val body = if (t.habit) WidgetActionActivity.KIND_HABIT_OPEN else WidgetActionActivity.KIND_OPEN
            v.setOnClickFillInIntent(R.id.w_chk, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, kind))
            v.setOnClickFillInIntent(R.id.w_item_body, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, body))
            return v
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 2
        override fun getItemId(position: Int): Long = items.getOrNull(position)?.let { if (it.habit) -it.id - 1 else it.id } ?: position.toLong()
        // a task can change under the same id (title, time, priority); the rows must be drawn again, never reused
        override fun hasStableIds(): Boolean = false
    }

    companion object {
        /** the widget's size in dp as the launcher reports it for the current orientation (the real size can differ a little) */
        fun sizeDp(ctx: Context, wid: Int): Pair<Float, Float> {
            val o = AppWidgetManager.getInstance(ctx).getAppWidgetOptions(wid)
            val land = ctx.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val w = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).takeIf { it > 0 } ?: 180
            val h = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 } ?: 110
            return w.toFloat() to h.toFloat()
        }

        /** the width the task text has: the widget minus its padding and the tick circle (a little spare; text is never stretched) */
        fun rowWidthDp(ctx: Context, wid: Int): Float = (sizeDp(ctx, wid).first - 74f).coerceAtLeast(40f)

        fun headWidthDp(ctx: Context, wid: Int, addDp: Float): Float = (sizeDp(ctx, wid).first - 24f - addDp - 6f).coerceAtLeast(50f)
    }
}
