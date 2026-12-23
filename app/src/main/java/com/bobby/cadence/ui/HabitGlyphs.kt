package com.bobby.cadence.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.bobby.cadence.R

/**
 * Habit icons: outline icons from Google's Material icon set (Apache License 2.0), kept as small vector files.
 * A habit stores "ic:<name>"; older habits may still hold an emoji, which keeps working.
 * The map is explicit so that the release build's resource shrinking does not remove the files.
 */
object HabitGlyphs {
    private const val PREFIX = "ic:"

    private val res: Map<String, Int> = mapOf(
        "alarm" to R.drawable.ic_h_alarm,
        "attach_money" to R.drawable.ic_h_attach_money,
        "bathtub" to R.drawable.ic_h_bathtub,
        "bedtime" to R.drawable.ic_h_bedtime,
        "bolt" to R.drawable.ic_h_bolt,
        "brightness_5" to R.drawable.ic_h_brightness_5,
        "brush" to R.drawable.ic_h_brush,
        "call" to R.drawable.ic_h_call,
        "change_history" to R.drawable.ic_h_change_history,
        "checklist" to R.drawable.ic_h_checklist,
        "circle" to R.drawable.ic_h_circle,
        "cleaning_services" to R.drawable.ic_h_cleaning_services,
        "cloud" to R.drawable.ic_h_cloud,
        "code" to R.drawable.ic_h_code,
        "computer" to R.drawable.ic_h_computer,
        "crop_square" to R.drawable.ic_h_crop_square,
        "diamond" to R.drawable.ic_h_diamond,
        "directions_bike" to R.drawable.ic_h_directions_bike,
        "directions_run" to R.drawable.ic_h_directions_run,
        "directions_walk" to R.drawable.ic_h_directions_walk,
        "done_all" to R.drawable.ic_h_done_all,
        "eco" to R.drawable.ic_h_eco,
        "edit_note" to R.drawable.ic_h_edit_note,
        "emoji_events" to R.drawable.ic_h_emoji_events,
        "event" to R.drawable.ic_h_event,
        "favorite" to R.drawable.ic_h_favorite,
        "favorite_border" to R.drawable.ic_h_favorite_border,
        "fitness_center" to R.drawable.ic_h_fitness_center,
        "flag" to R.drawable.ic_h_flag,
        "groups" to R.drawable.ic_h_groups,
        "health_and_safety" to R.drawable.ic_h_health_and_safety,
        "hexagon" to R.drawable.ic_h_hexagon,
        "hiking" to R.drawable.ic_h_hiking,
        "hotel" to R.drawable.ic_h_hotel,
        "language" to R.drawable.ic_h_language,
        "lightbulb" to R.drawable.ic_h_lightbulb,
        "local_cafe" to R.drawable.ic_h_local_cafe,
        "local_drink" to R.drawable.ic_h_local_drink,
        "local_fire_department" to R.drawable.ic_h_local_fire_department,
        "local_laundry_service" to R.drawable.ic_h_local_laundry_service,
        "lunch_dining" to R.drawable.ic_h_lunch_dining,
        "medication" to R.drawable.ic_h_medication,
        "menu_book" to R.drawable.ic_h_menu_book,
        "monitor_heart" to R.drawable.ic_h_monitor_heart,
        "mood" to R.drawable.ic_h_mood,
        "music_note" to R.drawable.ic_h_music_note,
        "nightlight" to R.drawable.ic_h_nightlight,
        "no_drinks" to R.drawable.ic_h_no_drinks,
        "palette" to R.drawable.ic_h_palette,
        "park" to R.drawable.ic_h_park,
        "pentagon" to R.drawable.ic_h_pentagon,
        "pets" to R.drawable.ic_h_pets,
        "phonelink_off" to R.drawable.ic_h_phonelink_off,
        "photo_camera" to R.drawable.ic_h_photo_camera,
        "piano" to R.drawable.ic_h_piano,
        "pool" to R.drawable.ic_h_pool,
        "psychology" to R.drawable.ic_h_psychology,
        "restaurant" to R.drawable.ic_h_restaurant,
        "rocket_launch" to R.drawable.ic_h_rocket_launch,
        "savings" to R.drawable.ic_h_savings,
        "school" to R.drawable.ic_h_school,
        "self_improvement" to R.drawable.ic_h_self_improvement,
        "set_meal" to R.drawable.ic_h_set_meal,
        "shopping_cart" to R.drawable.ic_h_shopping_cart,
        "shower" to R.drawable.ic_h_shower,
        "smoke_free" to R.drawable.ic_h_smoke_free,
        "spa" to R.drawable.ic_h_spa,
        "sports_basketball" to R.drawable.ic_h_sports_basketball,
        "sports_esports" to R.drawable.ic_h_sports_esports,
        "sports_gymnastics" to R.drawable.ic_h_sports_gymnastics,
        "sports_soccer" to R.drawable.ic_h_sports_soccer,
        "sports_tennis" to R.drawable.ic_h_sports_tennis,
        "square" to R.drawable.ic_h_square,
        "star" to R.drawable.ic_h_star,
        "timer" to R.drawable.ic_h_timer,
        "translate" to R.drawable.ic_h_translate,
        "trending_up" to R.drawable.ic_h_trending_up,
        "videogame_asset" to R.drawable.ic_h_videogame_asset,
        "volunteer_activism" to R.drawable.ic_h_volunteer_activism,
        "water_drop" to R.drawable.ic_h_water_drop,
        "wb_sunny" to R.drawable.ic_h_wb_sunny,
        "work" to R.drawable.ic_h_work,
        "yard" to R.drawable.ic_h_yard,
    )

    /** Icons that look like what a habit is about. */
    val habit: List<String> = listOf("alarm", "attach_money", "bathtub", "bedtime", "brush", "call", "checklist", "cleaning_services", "code", "computer", "directions_bike", "directions_run", "directions_walk", "done_all", "eco", "edit_note", "emoji_events", "event", "favorite", "fitness_center", "flag", "groups", "health_and_safety", "hiking", "hotel", "language", "lightbulb", "local_cafe", "local_drink", "local_laundry_service", "lunch_dining", "medication", "menu_book", "monitor_heart", "mood", "music_note", "nightlight", "no_drinks", "palette", "park", "pets", "phonelink_off", "photo_camera", "piano", "pool", "psychology", "restaurant", "savings", "school", "self_improvement", "set_meal", "shopping_cart", "shower", "smoke_free", "spa", "sports_basketball", "sports_esports", "sports_gymnastics", "sports_soccer", "sports_tennis", "star", "timer", "translate", "trending_up", "videogame_asset", "volunteer_activism", "water_drop", "wb_sunny", "work", "yard")

    /** Plain shapes and symbols for anything that is hard to put in a picture. */
    val shapes: List<String> = listOf("circle", "square", "hexagon", "change_history", "pentagon", "crop_square", "brightness_5", "cloud", "bolt", "diamond", "rocket_launch", "local_fire_department", "favorite_border")

    fun id(name: String): String = PREFIX + name
    fun isGlyph(icon: String): Boolean = icon.startsWith(PREFIX) && res.containsKey(icon.removePrefix(PREFIX))
    fun resOf(icon: String): Int? = res[icon.removePrefix(PREFIX)]
}

/** The icon of a habit drawn in [tint]; draws nothing for an emoji icon or none. */
@Composable
fun HabitGlyph(icon: String, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val r = if (icon.startsWith("ic:")) HabitGlyphs.resOf(icon) else null
    if (r != null) Icon(painterResource(r), contentDescription = null, tint = tint, modifier = modifier.size(size))
}
