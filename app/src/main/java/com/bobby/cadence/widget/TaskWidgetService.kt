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
                runBlocking { WidgetData.load(ctx, style.showAll, !style.hideCompleted).items }
            } catch (e: Exception) {
                items
            }
        }

        override fun onDestroy() {
            items = emptyList()
        }

        override fun getCount(): Int = items.size

        override fun getViewAt(position: Int): RemoteViews? {
            val t = items.getOrNull(position) ?: return null
            val accent = WidgetData.accent(ctx).main.toArgb()
            val v = RemoteViews(ctx.packageName, R.layout.widget_row)
            val labelColor = if (t.overdue) C.Danger.toArgb() else accent
            v.setImageViewBitmap(R.id.w_text, WidgetText.taskRow(ctx, style, widthDp, t.title, t.label, labelColor, t.done))
            if (t.done) {
                v.setImageViewResource(R.id.w_chk, R.drawable.widget_chk_done)
                v.setInt(R.id.w_chk, "setColorFilter", 0)
            } else {
                v.setImageViewResource(R.id.w_chk, R.drawable.widget_chk)
                // the ring takes the priority colour, a soft shade of the text colour when there is none
                v.setInt(R.id.w_chk, "setColorFilter", if (t.priority > 0) priorityColor(t.priority).toArgb() else (style.text and 0x00FFFFFF) or 0xB3000000.toInt())
            }
            val kind = if (t.done) WidgetActionActivity.KIND_OPEN else WidgetActionActivity.KIND_DONE
            v.setOnClickFillInIntent(R.id.w_chk, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, kind))
            v.setOnClickFillInIntent(R.id.w_item_body, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, WidgetActionActivity.KIND_OPEN))
            return v
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()
        override fun hasStableIds(): Boolean = true
    }

    companion object {
        /** the width the task text has: the widget minus its padding and the tick circle */
        fun rowWidthDp(ctx: Context, wid: Int): Float {
            val o = AppWidgetManager.getInstance(ctx).getAppWidgetOptions(wid)
            val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).takeIf { it > 0 } ?: 180
            // widget 10-12dp + list padding 6dp each side + tick 34dp + row padding
            return (w - 24f - 12f - 34f - 10f).coerceAtLeast(50f)
        }

        fun headWidthDp(ctx: Context, wid: Int, addDp: Float): Float {
            val o = AppWidgetManager.getInstance(ctx).getAppWidgetOptions(wid)
            val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).takeIf { it > 0 } ?: 180
            return (w - 24f - addDp - 4f).coerceAtLeast(50f)
        }
    }
}
