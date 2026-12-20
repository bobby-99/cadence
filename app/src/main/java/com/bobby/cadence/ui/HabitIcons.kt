package com.bobby.cadence.ui

/** Emoji suggestions for a habit name, and the common units for counting habits. */
object HabitIcons {
    val UNITS = listOf("glasses", "pages", "minutes", "km", "reps")

    private val words: List<Pair<List<String>, String>> = listOf(
        listOf("water", "drink", "hydrate", "glass") to "\uD83D\uDCA7",
        listOf("run", "jog", "cardio") to "\uD83C\uDFC3",
        listOf("walk", "steps", "stroll") to "\uD83D\uDEB6",
        listOf("meditat", "mindful", "breath") to "\uD83E\uDDD8",
        listOf("yoga", "stretch") to "\uD83E\uDDD8",
        listOf("read", "book", "pages") to "\uD83D\uDCDA",
        listOf("gym", "workout", "lift", "push", "pull", "exercise") to "\uD83D\uDCAA",
        listOf("sleep", "bed", "nap") to "\uD83D\uDE34",
        listOf("bike", "cycle", "cycling") to "\uD83D\uDEB4",
        listOf("swim") to "\uD83C\uDFCA",
        listOf("study", "learn", "revise", "course") to "\uD83E\uDDE0",
        listOf("journal", "write", "diary") to "\u270D\uFE0F",
        listOf("code", "coding", "program", "leetcode") to "\uD83D\uDCBB",
        listOf("clean", "tidy", "laundry", "dishes") to "\uD83E\uDDF9",
        listOf("floss", "brush", "teeth") to "\uD83E\uDEA5",
        listOf("vitamin", "medic", "pill", "tablet") to "\uD83D\uDC8A",
        listOf("fruit", "salad", "veg", "eat", "diet") to "\uD83E\uDD57",
        listOf("coffee", "tea") to "\u2615",
        listOf("smok", "vape") to "\uD83D\uDEAD",
        listOf("pray", "gratitude", "thank") to "\uD83D\uDE4F",
        listOf("save", "money", "budget") to "\uD83D\uDCB0",
        listOf("plant", "garden") to "\uD83C\uDF31",
        listOf("dog", "pet") to "\uD83D\uDC15",
        listOf("music", "guitar", "piano", "practice") to "\uD83C\uDFB8",
        listOf("shower", "bath") to "\uD83D\uDEBF",
        listOf("phone", "screen", "social") to "\uD83D\uDCF5",
    )

    /** Up to [max] distinct emoji whose keywords start a word of [name]. Empty for a blank or unmatched name. */
    fun suggest(name: String, max: Int = 4): List<String> {
        val ws = name.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length >= 3 }
        if (ws.isEmpty()) return emptyList()
        return words.filter { (keys, _) -> keys.any { k -> ws.any { it.startsWith(k) || k.startsWith(it) && it.length >= 4 } } }
            .map { it.second }.distinct().take(max)
    }
}
