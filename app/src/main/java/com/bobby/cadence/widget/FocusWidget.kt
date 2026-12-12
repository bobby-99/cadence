package com.bobby.cadence.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.text.TextPaint
import android.text.TextUtils
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.MainActivity
import com.bobby.cadence.R
import com.bobby.cadence.alarm.FocusEngine
import com.bobby.cadence.alarm.FocusReceiver
import com.bobby.cadence.alarm.FocusState
import com.bobby.cadence.data.Actions
import com.bobby.cadence.data.FocusSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** The Focus home-screen widget: focus time today, the top tag, this week and month, the streak, seven day bars and a start button. */
class FocusWidgetProvider : AppWidgetProvider() {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) = WidgetStyle.delete(context, appWidgetIds)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) =
        FocusWidget.refresh(context)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = FocusWidget.refresh(context)
}

object FocusWidget {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private class Stats(
        val today: Int, val week: Int, val month: Int,
        val topTags: List<Pair<String, Int>>,
        val streak: Int, val days: List<Int>,
        /** per day (oldest first) the seconds of each tag; untagged time is under "" */
        val dayTags: List<Map<String, Int>>,
    )

    /** Redraws the widgets and the tile from the timer's current state, in the background. Safe to call often. */
    fun refresh(ctx: Context) {
        val app = ctx.applicationContext
        scope.launch {
            try { WidgetLock.mutex.withLock { renderAll(app) } } catch (e: Exception) { }
        }
        try {
            TileService.requestListeningState(app, ComponentName(app, FocusTileService::class.java))
        } catch (e: Exception) {
        }
    }

    suspend fun renderAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, FocusWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val app = ctx.applicationContext as CadenceApp
        val theme = WidgetData.accent(ctx)
        val stats = stats(app)
        val fs = app.focus.state.value
        val goalMin = app.prefs.state.value.dailyGoalMin
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(
            ctx, 41,
            Intent(ctx, MainActivity::class.java).setAction(Actions.OPEN_FOCUS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags,
        )
        val play = PendingIntent.getBroadcast(
            ctx, 42, Intent(ctx, FocusReceiver::class.java).setAction(FocusEngine.ACTION_START), flags,
        )
        for (wid in ids) {
            val style = WidgetStyle.load(ctx, wid)
            val v = RemoteViews(ctx.packageName, if (WidgetBg.marked(style)) R.layout.widget_focus else R.layout.widget_focus_plain)
            val (wDp, hDp) = TaskWidgetService.sizeDp(ctx, wid)
            WidgetBg.apply(ctx, v, style, wDp, hDp, R.id.wf_bg, 24f)
            v.setImageViewBitmap(R.id.wf_card, draw(ctx, style, theme.main.toArgb(), wDp - 20f, hDp - 20f, stats, fs, goalMin, app.prefs.state.value))
            v.setContentDescription(R.id.wf_card, "Focus today " + dur(stats.today) + ", streak " + stats.streak + " days")
            v.setOnClickPendingIntent(R.id.wf_card, open)
            v.setOnClickPendingIntent(R.id.wf_play, play)
            try { mgr.updateAppWidget(wid, v) } catch (e: Exception) { }
        }
    }

    private suspend fun stats(app: CadenceApp): Stats {
        val all: List<FocusSession> = try { app.db.focusDao().getAll() } catch (e: Exception) { emptyList() }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        fun dayOf(s: FocusSession): LocalDate = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
        val perDay = HashMap<LocalDate, Int>()
        for (s in all) { val d = dayOf(s); perDay[d] = (perDay[d] ?: 0) + s.seconds }
        val days = (6 downTo 0).map { perDay[today.minusDays(it.toLong())] ?: 0 }
        val weekStart = today.minusDays(6)
        val tags = HashMap<String, Int>()
        for (s in all) if (s.tag.isNotBlank() && !dayOf(s).isBefore(weekStart)) tags[s.tag] = (tags[s.tag] ?: 0) + s.seconds
        val top = tags.entries.sortedByDescending { it.value }.take(2).map { it.key to it.value }
        val dayTags = (6 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            val m = HashMap<String, Int>()
            for (s in all) if (dayOf(s) == d) m[s.tag] = (m[s.tag] ?: 0) + s.seconds
            m as Map<String, Int>
        }
        val month = all.filter { val d = dayOf(it); d.year == today.year && d.month == today.month }.sumOf { it.seconds }
        // the streak counts back from today, or from yesterday while today has nothing yet
        var d = if ((perDay[today] ?: 0) > 0) today else today.minusDays(1)
        var streak = 0
        while ((perDay[d] ?: 0) > 0) { streak++; d = d.minusDays(1) }
        return Stats(days.last(), days.sum(), month, top, streak, days, dayTags)
    }

    private fun dur(sec: Int): String {
        val m = sec / 60
        return when {
            m < 60 -> "${m}m"
            m % 60 == 0 -> "${m / 60}h"
            else -> "${m / 60}h ${m % 60}m"
        }
    }

    private fun draw(ctx: Context, s: WidgetStyle, accent: Int, wDp: Float, hDp: Float, st: Stats, fs: FocusState, goalMin: Int, cfg: com.bobby.cadence.data.AppSettings): Bitmap {
        val density = ctx.resources.displayMetrics.density
        val bw = (wDp * density).toInt().coerceIn(40, 1600)
        val bh = (hDp * density).toInt().coerceIn(40, 1600)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // everything below is laid out for a 330 x 150 card and scaled to fit
        val k = minOf(wDp / 330f, hDp / 150f).coerceIn(0.55f, 1.5f)
        c.scale(density * k, density * k)
        val W = wDp / k
        val H = hDp / k

        fun text(color: Int, size: Float, weight: Int, align: Paint.Align = Paint.Align.LEFT) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; typeface = WidgetText.fontFor(ctx, weight); textAlign = align
        }
        fun fit(t: String, p: TextPaint, max: Float) = TextUtils.ellipsize(t, p, max.coerceAtLeast(10f), TextUtils.TruncateAt.END).toString()

        val xr = W * 0.55f
        val leftMax = xr - 14f

        // ---- left: the big number and the totals ----
        val now = System.currentTimeMillis()
        val (big, cap) = when {
            fs.active && fs.running && fs.mode == 0 -> {
                val end = now + fs.remaining(now)
                val pattern = if (android.text.format.DateFormat.is24HourFormat(ctx)) "H:mm" else "h:mm"
                java.time.format.DateTimeFormatter.ofPattern(pattern).format(Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault())) to
                    (if (fs.phase == 0) "Focus ends" else "Break ends")
            }
            fs.active && fs.running -> dur((fs.elapsed(now) / 1000L).toInt()) to "Focusing"
            fs.active -> dur(((if (fs.mode == 0) fs.remaining(now) else fs.elapsed(now)) / 1000L).toInt().coerceAtLeast(60)) to (if (fs.waiting) "Ready" else "Paused")
            else -> dur(st.today) to "Focus today"
        }
        val bigP = text(s.text, 42f, 800)
        c.drawText(fit(big, bigP, leftMax), 6f, 46f, bigP)
        val capP = text(s.text, 17f, 700)
        c.drawText(fit(cap, capP, leftMax), 6f, 70f, capP)

        val dim = text(s.dim, 15f, 600)
        val lines = ArrayList<Pair<String, String?>>()
        val tagLines = if (st.topTags.size > 1 && H >= 120f) st.topTags else st.topTags.take(1)
        for ((tg, sec) in tagLines) lines.add("$tg  ${dur(sec)}" to tg)
        lines.add("Week  ${dur(st.week)}" to null)
        lines.add("Month  ${dur(st.month)}" to null)
        val gap = ((H - 84f) / lines.size).coerceIn(15f, 23f)
        var y = H - 6f - gap * (lines.size - 1)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        for ((t, tg) in lines) {
            if (tg != null) {
                dot.color = com.bobby.cadence.data.TagColors.argb(cfg.tagColor(tg))
                c.drawCircle(11f, y - 5.5f, 5f, dot)
                c.drawText(fit(t, dim, leftMax - 22f), 23f, y, dim)
            } else c.drawText(fit(t, dim, leftMax), 6f, y, dim)
            y += gap
        }

        // ---- right: streak, bars, play button ----
        val numP = text(s.text, 34f, 800)
        c.drawText(st.streak.toString(), xr, 38f, numP)
        val streakP = text(s.text, 16f, 700)
        c.drawText(fit("Streak days", streakP, W - xr - 6f), xr, 62f, streakP)

        val goalSec = if (goalMin > 0) goalMin * 60f else 3600f
        val barsTop = 78f
        val labelBase = H - 6f
        val barsBottom = (labelBase - 16f).coerceAtLeast(barsTop + 24f)
        val availW = (W - 6f) - xr
        val bgap = 6f
        val barW = ((availW - bgap * 6) / 7f).coerceAtLeast(6f)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (s.text and 0x00FFFFFF) or (0x24 shl 24) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val today = LocalDate.now()
        for (i in 0..6) {
            val x = xr + i * (barW + bgap)
            val r = barW / 2f
            c.drawRoundRect(RectF(x, barsTop, x + barW, barsBottom), r, r, track)
            val sec = st.days[i]
            if (sec > 0) {
                val frac = (sec / goalSec).coerceIn(0.14f, 1f)
                val top = barsBottom - (barsBottom - barsTop) * frac
                // the bar is stacked by tag, each in its own colour; the biggest tag sits at the bottom
                val parts = st.dayTags[i].entries.sortedByDescending { it.value }
                val total = parts.sumOf { it.value }.coerceAtLeast(1)
                c.save()
                c.clipPath(Path().apply { addRoundRect(RectF(x, top, x + barW, barsBottom), r, r, Path.Direction.CW) })
                var yy = barsBottom
                for ((tg, v) in parts) {
                    val h = (barsBottom - top) * v / total
                    fill.color = if (tg.isBlank()) accent else com.bobby.cadence.data.TagColors.argb(cfg.tagColor(tg))
                    c.drawRect(x, yy - h, x + barW, yy, fill)
                    yy -= h
                }
                c.restore()
            }
            val label = today.minusDays((6 - i).toLong()).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
            c.drawText(label, x + barW / 2f, labelBase, text(if (i == 6) s.text else s.dim, 12f, if (i == 6) 800 else 600, Paint.Align.CENTER))
        }

        // the round button sits where the 56 dp tap area is: top right of the card
        val cx = W - 28f / k
        val cy = 28f / k
        val rr = 24f / k
        c.drawCircle(cx, cy, rr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (s.text and 0x00FFFFFF) or (0x2E shl 24) })
        val ip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = s.text }
        if (fs.active && fs.running) {
            val u = rr * 0.34f
            c.drawRoundRect(RectF(cx - u * 1.05f, cy - u, cx - u * 0.2f, cy + u), 2f, 2f, ip)
            c.drawRoundRect(RectF(cx + u * 0.2f, cy - u, cx + u * 1.05f, cy + u), 2f, 2f, ip)
        } else {
            val u = rr * 0.42f
            val p = Path().apply { moveTo(cx - u * 0.6f, cy - u); lineTo(cx + u * 1.0f, cy); lineTo(cx - u * 0.6f, cy + u); close() }
            c.drawPath(p, ip)
        }
        return bmp
    }
}

/** Quick Settings tile: tap to start a focus round; while one is running a tap pauses or resumes it. */
class FocusTileService : TileService() {
    override fun onStartListening() = update()

    override fun onClick() {
        val go = { (application as CadenceApp).focus.quickStart(); update() }
        if (isLocked) unlockAndRun { go() } else go()
    }

    private fun update() {
        val tile = qsTile ?: return
        val fs = (application as CadenceApp).focus.state.value
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_focus)
        tile.label = getString(R.string.tile_focus_label)
        tile.state = if (fs.active && fs.running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) {
            val now = System.currentTimeMillis()
            val sub = when {
                fs.active && fs.running && fs.mode == 0 -> {
                    val pattern = if (android.text.format.DateFormat.is24HourFormat(this)) "H:mm" else "h:mm a"
                    "Until " + java.time.format.DateTimeFormatter.ofPattern(pattern).format(Instant.ofEpochMilli(now + fs.remaining(now)).atZone(ZoneId.systemDefault()))
                }
                fs.active && fs.running -> "Focusing"
                fs.active -> "Paused"
                else -> "Start"
            }
            tile.subtitle = sub
        }
        tile.updateTile()
    }
}
