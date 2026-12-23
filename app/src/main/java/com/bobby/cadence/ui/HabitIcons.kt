package com.bobby.cadence.ui

/** Emoji suggestions for a habit name, and the common units for counting habits. */
object HabitIcons {
    val UNITS = listOf("glasses", "pages", "minutes", "km", "reps")

    private val words: List<Pair<List<String>, String>> = listOf(
        listOf("water", "drink", "hydrate", "glass") to "ic:water_drop",
        listOf("run", "jog", "cardio") to "ic:directions_run",
        listOf("walk", "steps", "stroll") to "ic:directions_walk",
        listOf("meditat", "mindful", "breath") to "ic:self_improvement",
        listOf("yoga", "stretch") to "ic:self_improvement",
        listOf("read", "book", "pages") to "ic:menu_book",
        listOf("gym", "workout", "lift", "push", "pull", "exercise") to "ic:fitness_center",
        listOf("sleep", "bed", "nap") to "ic:bedtime",
        listOf("bike", "cycle", "cycling") to "ic:directions_bike",
        listOf("swim") to "ic:pool",
        listOf("study", "learn", "revise", "course") to "ic:psychology",
        listOf("journal", "write", "diary") to "ic:edit_note",
        listOf("code", "coding", "program", "leetcode") to "ic:code",
        listOf("clean", "tidy", "laundry", "dishes") to "ic:cleaning_services",
        listOf("floss", "brush", "teeth") to "ic:health_and_safety",
        listOf("vitamin", "medic", "pill", "tablet") to "ic:medication",
        listOf("fruit", "salad", "veg", "eat", "diet") to "ic:restaurant",
        listOf("coffee", "tea") to "ic:local_cafe",
        listOf("smok", "vape") to "ic:smoke_free",
        listOf("pray", "gratitude", "thank") to "ic:volunteer_activism",
        listOf("save", "money", "budget") to "ic:savings",
        listOf("plant", "garden") to "ic:eco",
        listOf("dog", "pet") to "ic:pets",
        listOf("music", "guitar", "piano", "practice") to "ic:music_note",
        listOf("shower", "bath") to "ic:shower",
        listOf("phone", "screen", "social") to "ic:phonelink_off",
    )

    /** Up to [max] distinct emoji whose keywords start a word of [name]. Empty for a blank or unmatched name. */
    fun suggest(name: String, max: Int = 4): List<String> {
        val ws = name.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length >= 3 }
        if (ws.isEmpty()) return emptyList()
        return words.filter { (keys, _) -> keys.any { k -> ws.any { it.startsWith(k) || k.startsWith(it) && it.length >= 4 } } }
            .map { it.second }.distinct().take(max)
    }
}
