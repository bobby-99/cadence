package com.bobby.cadence.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.R
import com.bobby.cadence.ui.CustomFont
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Widgets can only use the phone's own fonts for text, so the widget text is drawn here as small pictures in the
 * font chosen in Settings (Manrope, Google Sans, system, or the person's own file).
 */
object WidgetText {
    fun fontFor(ctx: Context, weight: Int): Typeface {
        val font = (ctx.applicationContext as CadenceApp).prefs.state.value.font
        return try {
            when (font) {
                0 -> res(ctx, when { weight >= 800 -> R.font.manrope_extrabold; weight >= 700 -> R.font.manrope_bold; weight >= 600 -> R.font.manrope_semibold; weight >= 500 -> R.font.manrope_medium; else -> R.font.manrope_regular })
                1 -> res(ctx, when { weight >= 700 -> R.font.googlesans_bold; weight >= 600 -> R.font.googlesans_semibold; weight >= 500 -> R.font.googlesans_medium; else -> R.font.googlesans_regular })
                4 -> res(ctx, when { weight >= 700 -> R.font.googlesansflex_bold; weight >= 600 -> R.font.googlesansflex_semibold; weight >= 500 -> R.font.googlesansflex_medium; else -> R.font.googlesansflex_regular })
                CustomFont.CHOICE -> {
                    val f = CustomFont.file(ctx)
                    weighted(if (f.exists()) Typeface.createFromFile(f) else Typeface.SANS_SERIF, weight)
                }
                else -> weighted(Typeface.SANS_SERIF, weight)
            }
        } catch (e: Exception) {
            Typeface.SANS_SERIF
        }
    }

    private fun res(ctx: Context, id: Int): Typeface = ResourcesCompat.getFont(ctx, id) ?: Typeface.SANS_SERIF

    private fun weighted(base: Typeface, weight: Int): Typeface =
        if (Build.VERSION.SDK_INT >= 28) Typeface.create(base, weight, false)
        else Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)

    /** the system "font size" setting, so widget text grows and shrinks with it like any other text (kept within sensible limits) */
    private fun scale(ctx: Context, s: WidgetStyle? = null): Float = ctx.resources.configuration.fontScale.coerceIn(0.85f, 1.4f) * (s?.textMult ?: 1f)

    private fun paint(ctx: Context, color: Int, sizeDp: Float, weight: Int, st: WidgetStyle? = null): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizeDp * ctx.resources.displayMetrics.density * scale(ctx, st)
            typeface = fontFor(ctx, weight)
        }

    private fun bitmap(ctx: Context, wDp: Float, hDp: Float): Bitmap {
        val d = ctx.resources.displayMetrics.density
        return Bitmap.createBitmap((wDp * d).toInt().coerceAtLeast(1), (hDp * d).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    }

    private fun fit(text: String, p: TextPaint, maxPx: Float): String =
        TextUtils.ellipsize(text, p, maxPx.coerceAtLeast(1f), TextUtils.TruncateAt.END).toString()

    /** height of the date block in dp, which follows the font size */
    fun headerHeightDp(ctx: Context, s: WidgetStyle? = null): Float = 52f * scale(ctx, s)

    /**
     * A flat rounded rectangle with the colour and see-through level baked in. Drawn at a third of the resolution (it is only a fill) and
     * stretched by the widget, so the opacity does not depend on any view tint or alpha setting.
     */
    fun roundedFill(ctx: Context, wDp: Float, hDp: Float, radiusDp: Float, argb: Int): Bitmap {
        val d = ctx.resources.displayMetrics.density * 0.35f
        val w = (wDp * d).toInt().coerceIn(8, 1200)
        val h = (hDp * d).toInt().coerceIn(8, 1200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = argb }
        val r = radiusDp * d
        Canvas(bmp).drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, p)
        return bmp
    }

    /** The date block of the 2x2 widget: "Today", the day number big, then weekday and month; the task count on the right. */
    fun dateHeader(ctx: Context, s: WidgetStyle, widthDp: Float, today: LocalDate, count: String): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val k = d * scale(ctx, s)
        val bmp = bitmap(ctx, widthDp, headerHeightDp(ctx))
        val c = Canvas(bmp)
        val small = paint(ctx, s.dim, 12f, 600, s)
        c.drawText("Today", 2 * d, 15 * k, small)
        val big = paint(ctx, s.text, 30f, 800, s)
        val day = today.dayOfMonth.toString()
        c.drawText(day, 2 * d, 46 * k, big)
        val sub = paint(ctx, s.dim, 12f, 600, s)
        val label = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + ", " + today.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        c.drawText(label, 2 * d + big.measureText(day) + 7 * d, 45 * k, sub)
        val cnt = paint(ctx, s.dim, 11f, 500, s)
        c.drawText(count, bmp.width - cnt.measureText(count) - 2 * d, 15 * k, cnt)
        return bmp
    }

    /** The two-line heading of the list widget ("Today" and "3 tasks"). */
    fun listHeader(ctx: Context, s: WidgetStyle, widthDp: Float, heading: String, sub: String): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val k = d * scale(ctx, s)
        val bmp = bitmap(ctx, widthDp, 42f * scale(ctx, s))
        val c = Canvas(bmp)
        val t = paint(ctx, s.text, 18f, 700, s)
        c.drawText(fit(heading, t, bmp.width - 8 * d), 4 * d, 21 * k, t)
        val p = paint(ctx, s.dim, 11f, 500, s)
        c.drawText(fit(sub, p, bmp.width - 8 * d), 4 * d, 36 * k, p)
        return bmp
    }

    fun message(ctx: Context, s: WidgetStyle, text: String, widthDp: Float): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val k = d * scale(ctx, s)
        val bmp = bitmap(ctx, widthDp, 40f * scale(ctx, s))
        val p = paint(ctx, s.dim, 14f, 500, s)
        Canvas(bmp).drawText(text, (bmp.width - p.measureText(text)) / 2f, 24 * k, p)
        return bmp
    }

    /** A single line of text, vertically centred (the "Add a task" bar). */
    fun label(ctx: Context, s: WidgetStyle, widthDp: Float, text: String): Bitmap {
        val bmp = bitmap(ctx, widthDp, 40f * scale(ctx, s))
        val p = paint(ctx, s.dim, 15f, 500, s)
        val shown = fit(text, p, bmp.width.toFloat())
        Canvas(bmp).drawText(shown, 0f, bmp.height / 2f - (p.ascent() + p.descent()) / 2f, p)
        return bmp
    }

    private fun bitmapPx(wPx: Int, hPx: Int): Bitmap = Bitmap.createBitmap(wPx.coerceAtLeast(1), hPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)

    /**
     * A task's title, as wide as its text (shortened with "..." when it would pass [maxWidthDp]). Nothing here is aligned to the
     * right, so a widget a little narrower than the launcher reported just trims the end instead of losing the whole title.
     */
    fun taskTitle(ctx: Context, s: WidgetStyle, maxWidthDp: Float, title: String, done: Boolean): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val k = d * scale(ctx, s)
        val tp = paint(ctx, if (done) s.dim else s.text, if (s.compact) 13f else 14f, 600, s)
        if (done) tp.isStrikeThruText = true
        val shown = fit(title, tp, maxWidthDp.coerceAtLeast(40f) * d)
        val w = Math.ceil(tp.measureText(shown).toDouble()).toInt() + (4 * d).toInt()
        val h = ((if (s.compact) 28f else 22f) * scale(ctx, s) * d).toInt()
        val bmp = bitmapPx(w, h)
        Canvas(bmp).drawText(shown, 2 * d, h / 2f - (tp.ascent() + tp.descent()) / 2f, tp)
        return bmp
    }

    /** The time, day or "Overdue" of a task, as wide as its text. */
    fun taskLabel(ctx: Context, s: WidgetStyle, label: String, labelColor: Int, maxWidthDp: Float): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val lp = paint(ctx, labelColor, 11f, 500, s)
        val shown = fit(label, lp, maxWidthDp.coerceAtLeast(40f) * d)
        val w = Math.ceil(lp.measureText(shown).toDouble()).toInt() + (4 * d).toInt()
        val h = ((if (s.compact) 28f else 16f) * scale(ctx, s) * d).toInt()
        val bmp = bitmapPx(w, h)
        Canvas(bmp).drawText(shown, 2 * d, h / 2f - (lp.ascent() + lp.descent()) / 2f, lp)
        return bmp
    }
}
