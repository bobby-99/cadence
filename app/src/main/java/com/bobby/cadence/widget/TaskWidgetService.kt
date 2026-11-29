package com.bobby.cadence.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.compose.ui.graphics.toArgb
import com.bobby.cadence.R
import com.bobby.cadence.ui.C
import com.bobby.cadence.ui.priorityColor
import kotlinx.coroutines.runBlocking

/** Feeds the scrolling task list inside the widget. */
class TaskWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory = Factory(applicationContext)

    private class Factory(private val ctx: Context) : RemoteViewsService.RemoteViewsFactory {
        private var items: List<WidgetData.Item> = emptyList()

        override fun onCreate() {}

        override fun onDataSetChanged() {
            items = try {
                runBlocking { WidgetData.load(ctx).items }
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
            val v = RemoteViews(ctx.packageName, R.layout.widget_item)
            v.setTextViewText(R.id.w_item_title, t.title)
            v.setTextViewText(R.id.w_item_time, t.label)
            v.setTextColor(R.id.w_item_time, if (t.overdue) C.Danger.toArgb() else accent)
            // the ring takes the priority colour, plain white when there is none
            v.setInt(R.id.w_chk, "setColorFilter", if (t.priority > 0) priorityColor(t.priority).toArgb() else 0xB3FFFFFF.toInt())
            v.setOnClickFillInIntent(R.id.w_chk, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, WidgetActionActivity.KIND_DONE))
            v.setOnClickFillInIntent(R.id.w_item_body, Intent().putExtra(WidgetActionActivity.EXTRA_ID, t.id).putExtra(WidgetActionActivity.EXTRA_KIND, WidgetActionActivity.KIND_OPEN))
            return v
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()
        override fun hasStableIds(): Boolean = true
    }
}
