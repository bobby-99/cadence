package com.bobby.cadence.widget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils

/** How one home-screen widget looks and what it shows; chosen on the "Customize widget" screen, kept per widget. */
data class WidgetStyle(
    /** off: only today, late and undated tasks (the usual list); on: every open task */
    val showAll: Boolean = false,
    /** off: tasks finished today stay in the list, struck through */
    val hideCompleted: Boolean = false,
    val compact: Boolean = false,
    val bg: Int = DEFAULT_BG,
    /** 0 (see-through) to 100 (solid) */
    val opacity: Int = DEFAULT_OPACITY,
    /** Samsung One UI 7+: blur the wallpaper behind the widget (needs a see-through background) */
    val blur: Boolean = true,
    /** 0 small, 1 normal, 2 large: on top of the phone's own font size */
    val textSize: Int = 1,
    /** most tasks listed: 5, 10 or 25 */
    val maxRows: Int = 25,
    /** 0 = the app's own order, 1 = priority first, 2 = A to Z */
    val sort: Int = 0,
    /** the tick circle takes the task's priority colour */
    val priorityRings: Boolean = true,
    /** show the round + button in the header */
    val showAdd: Boolean = true,
    /** list the habits that are due today under the tasks; a tap on the circle ticks or counts one */
    val showHabits: Boolean = false,
) {
    val textMult: Float get() = when (textSize) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }
    val light: Boolean get() = ColorUtils.calculateLuminance(bg) > 0.5
    val text: Int get() = if (light) 0xFF111114.toInt() else 0xFFF5F5F7.toInt()
    val dim: Int get() = if (light) 0xFF5A5A62.toInt() else 0xFFA1A1A6.toInt()
    /** the inner card: the background nudged towards black or white */
    val panel: Int get() = ColorUtils.blendARGB(bg, if (light) Color.BLACK else Color.WHITE, 0.10f)
    val alpha255: Int get() = (opacity.coerceIn(0, 100) * 255) / 100
    /** the colours with the see-through level already in them */
    val bgArgb: Int get() = (bg and 0x00FFFFFF) or (alpha255 shl 24)
    val panelArgb: Int get() = (panel and 0x00FFFFFF) or (alpha255 shl 24)

    companion object {
        const val DEFAULT_BG = 0xFF000000.toInt()
        const val DEFAULT_OPACITY = 95
        private const val FILE = "cadence_widget_style"

        fun load(ctx: Context, id: Int): WidgetStyle {
            val sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val d = WidgetStyle()
            return WidgetStyle(
                showAll = sp.getBoolean("$id.showAll", d.showAll),
                hideCompleted = sp.getBoolean("$id.hideCompleted", d.hideCompleted),
                compact = sp.getBoolean("$id.compact", d.compact),
                bg = sp.getInt("$id.bg", d.bg),
                opacity = sp.getInt("$id.opacity", d.opacity),
                blur = sp.getBoolean("$id.blur", d.blur),
                textSize = sp.getInt("$id.textSize", d.textSize).coerceIn(0, 2),
                maxRows = sp.getInt("$id.maxRows", d.maxRows).let { if (it <= 5) 5 else if (it <= 10) 10 else 25 },
                sort = sp.getInt("$id.sort", d.sort).coerceIn(0, 2),
                priorityRings = sp.getBoolean("$id.priorityRings", d.priorityRings),
                showAdd = sp.getBoolean("$id.showAdd", d.showAdd),
                showHabits = sp.getBoolean("$id.showHabits", d.showHabits),
            )
        }

        fun save(ctx: Context, id: Int, s: WidgetStyle) {
            ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putBoolean("$id.showAll", s.showAll)
                .putBoolean("$id.hideCompleted", s.hideCompleted)
                .putBoolean("$id.compact", s.compact)
                .putInt("$id.bg", s.bg)
                .putInt("$id.opacity", s.opacity)
                .putBoolean("$id.blur", s.blur)
                .putInt("$id.textSize", s.textSize)
                .putInt("$id.maxRows", s.maxRows)
                .putInt("$id.sort", s.sort)
                .putBoolean("$id.priorityRings", s.priorityRings)
                .putBoolean("$id.showAdd", s.showAdd)
                .putBoolean("$id.showHabits", s.showHabits)
                .apply()
        }

        fun delete(ctx: Context, ids: IntArray) {
            val e = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            for (id in ids) for (k in listOf("showAll", "hideCompleted", "compact", "bg", "opacity", "blur", "textSize", "maxRows", "sort", "priorityRings", "showAdd")) e.remove("$id.$k")
            e.apply()
        }
    }
}

/**
 * The widget background. From Android 12 the view with the id android:id/background is the one the home screen rounds (and Samsung
 * One UI blurs), so a rounded shape on it is tinted with the colour and the opacity directly. Before Android 12 nothing rounds it,
 * so a rounded picture drawn by the app is shown instead. On Samsung phones with One UI 7 or newer the blur can be switched off in
 * Customize: the widget then uses a layout without that id and draws its own rounded background.
 */
object WidgetBg {
    /** the Samsung blur behind widgets exists from One UI 7 (Android 15) */
    val samsungBlur: Boolean get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true) && Build.VERSION.SDK_INT >= 35

    /** whether this widget uses the layout whose root carries android:id/background */
    fun marked(style: WidgetStyle): Boolean = !(samsungBlur && !style.blur)

    fun apply(ctx: Context, v: RemoteViews, style: WidgetStyle, wDp: Float, hDp: Float, fallbackImageId: Int, radiusDp: Float) {
        if (samsungBlur && marked(style)) {
            // One UI blurs what is behind the view that carries android:id/background, tinted by that view's plain colour.
            // It only does so for a colour that is not fully clear and not fully solid (alpha 1 to 254), and it rounds the corners itself.
            val a = style.alpha255.coerceIn(1, 254)
            v.setInt(android.R.id.background, "setBackgroundColor", (style.bg and 0x00FFFFFF) or (a shl 24))
            v.setViewVisibility(fallbackImageId, View.GONE)
        } else if (Build.VERSION.SDK_INT >= 31 && marked(style)) {
            v.setColorStateList(android.R.id.background, "setBackgroundTintList", ColorStateList.valueOf(style.bgArgb))
            v.setViewVisibility(fallbackImageId, View.GONE)
        } else {
            v.setInt(if (marked(style)) android.R.id.background else com.bobby.cadence.R.id.w_root, "setBackgroundColor", 0)
            v.setViewVisibility(fallbackImageId, View.VISIBLE)
            v.setImageViewBitmap(fallbackImageId, WidgetText.roundedFill(ctx, wDp, hDp, radiusDp, style.bgArgb))
        }
    }
}
