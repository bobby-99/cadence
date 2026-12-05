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

    private fun paint(ctx: Context, color: Int, sizeDp: Float, weight: Int): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizeDp * ctx.resources.displayMetrics.density
            typeface = fontFor(ctx, weight)
        }

    private fun bitmap(ctx: Context, wDp: Float, hDp: Float): Bitmap {
        val d = ctx.resources.displayMetrics.density
        return Bitmap.createBitmap((wDp * d).toInt().coerceAtLeast(1), (hDp * d).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    }

    private fun fit(text: String, p: TextPaint, maxPx: Float): String =
        TextUtils.ellipsize(text, p, maxPx.coerceAtLeast(1f), TextUtils.TruncateAt.END).toString()

    /** The date block of the 2x2 widget: "Today", the day number big, then weekday and month; the task count on the right. */
    fun dateHeader(ctx: Context, s: WidgetStyle, widthDp: Float, today: LocalDate, count: String): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val bmp = bitmap(ctx, widthDp, 52f)
        val c = Canvas(bmp)
        val small = paint(ctx, s.dim, 12f, 600)
        c.drawText("Today", 2 * d, 15 * d, small)
        val big = paint(ctx, s.text, 30f, 800)
        val day = today.dayOfMonth.toString()
        c.drawText(day, 2 * d, 46 * d, big)
        val sub = paint(ctx, s.dim, 12f, 600)
        val label = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + ", " + today.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        c.drawText(label, 2 * d + big.measureText(day) + 7 * d, 45 * d, sub)
        val cnt = paint(ctx, s.dim, 11f, 500)
        c.drawText(count, bmp.width - cnt.measureText(count) - 2 * d, 15 * d, cnt)
        return bmp
    }

    /** The two-line heading of the list widget ("Today" and "3 tasks"). */
    fun listHeader(ctx: Context, s: WidgetStyle, widthDp: Float, heading: String, sub: String): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val bmp = bitmap(ctx, widthDp, 42f)
        val c = Canvas(bmp)
        val t = paint(ctx, s.text, 18f, 700)
        c.drawText(fit(heading, t, bmp.width - 8 * d), 4 * d, 21 * d, t)
        val p = paint(ctx, s.dim, 11f, 500)
        c.drawText(fit(sub, p, bmp.width - 8 * d), 4 * d, 36 * d, p)
        return bmp
    }

    fun message(ctx: Context, s: WidgetStyle, text: String, widthDp: Float): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val bmp = bitmap(ctx, widthDp, 40f)
        val p = paint(ctx, s.dim, 14f, 500)
        Canvas(bmp).drawText(text, (bmp.width - p.measureText(text)) / 2f, 24 * d, p)
        return bmp
    }

    /** One task row: the title, and the time or "Overdue" beside it (compact) or under it. */
    fun taskRow(ctx: Context, s: WidgetStyle, widthDp: Float, title: String, label: String, labelColor: Int, done: Boolean): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val compact = s.compact
        val bmp = bitmap(ctx, widthDp, if (compact) 30f else 40f)
        val c = Canvas(bmp)
        val tp = paint(ctx, if (done) s.dim else s.text, if (compact) 13f else 14f, 600)
        if (done) tp.isStrikeThruText = true
        val lp = paint(ctx, labelColor, if (compact) 11f else 11f, 500)
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        if (compact) {
            val lw = if (label.isEmpty()) 0f else lp.measureText(label) + 8 * d
            val shown = fit(title, tp, w - lw - 2 * d)
            c.drawText(shown, 2 * d, h / 2f - (tp.ascent() + tp.descent()) / 2f, tp)
            if (label.isNotEmpty()) c.drawText(label, w - lw + 8 * d, h / 2f - (lp.ascent() + lp.descent()) / 2f, lp)
        } else if (label.isEmpty()) {
            c.drawText(fit(title, tp, w - 2 * d), 2 * d, h / 2f - (tp.ascent() + tp.descent()) / 2f, tp)
        } else {
            c.drawText(fit(title, tp, w - 2 * d), 2 * d, 17 * d, tp)
            c.drawText(fit(label, lp, w - 2 * d), 2 * d, 33 * d, lp)
        }
        return bmp
    }
}
