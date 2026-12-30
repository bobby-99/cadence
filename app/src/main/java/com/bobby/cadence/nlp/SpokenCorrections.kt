package com.bobby.cadence.nlp

/**
 * Spoken corrections, so dictation can be talked through like a conversation:
 * "buy milk tomorrow, actually Friday" becomes "buy milk Friday",
 * "call Sam scratch that" drops the call, and "that's all" ends the dictation.
 * Works on the recognised text only, so it needs no network or extra engine.
 */
object SpokenCorrections {
    data class Result(val text: String, val finished: Boolean)

    private val DONE = Regex("""[\s,.;]*\b(?:that'?s all|that is all|that'?s it|i'?m done|i am done)\b[.!\s]*$""", RegexOption.IGNORE_CASE)
    private val CANCEL = Regex(
        """(?<!don't )(?<!do not )(?<!not )\b(?:scratch that|never ?mind(?: that)?|forget (?:that|it)|delete that|remove that|cancel that)\b[\s,.;!]*""",
        RegexOption.IGNORE_CASE,
    )
    private val CHANGE = Regex("""\b(?:no,? wait|wait,? no|actually|i mean|sorry,? i meant|make that|change that to)\b[\s,]*""", RegexOption.IGNORE_CASE)
    private val BOUNDARY = Regex("""[.;!?\n]\s*|\s+(?:and then|and|then|also|next)\s+""", RegexOption.IGNORE_CASE)

    private val TRAILING_JOIN = Regex("""\s+(?:and then|and|then|also|next)\s*$""", RegexOption.IGNORE_CASE)

    /** Where the last spoken item before [end] begins. */
    private fun segmentStart(text: String, end: Int): Int {
        var start = 0
        for (m in BOUNDARY.findAll(text.substring(0, end).trimEnd(' ', ',', '.', ';'))) start = m.range.last + 1
        return start
    }

    fun apply(input: String, parser: TaskParser = TaskParser()): Result {
        var text = input.trim()
        var finished = false
        val d = DONE.find(text)
        if (d != null && d.range.first > 0) {
            text = text.substring(0, d.range.first).trim()
            finished = true
        }
        var guard = 0
        while (guard++ < 20) {
            val c = CANCEL.find(text)
            val ch = CHANGE.find(text)
            val first = listOfNotNull(c, ch).minByOrNull { it.range.first } ?: break
            if (first === c) {
                val start = segmentStart(text, c!!.range.first)
                val head = text.substring(0, start).replace(TRAILING_JOIN, "")
                text = (head + text.substring(c.range.last + 1)).trim()
            } else {
                val m = ch!!
                if (m.range.first == 0) {
                    text = text.substring(m.range.last + 1).trim()
                    continue
                }
                val start = segmentStart(text, m.range.first)
                val prior = text.substring(start, m.range.first).trimEnd(' ', ',', '.', ';')
                val rest = text.substring(m.range.last + 1).trim()
                val kinds = parser.parse(rest.takeWhile { it != '.' && it != ';' }).tokens.map { it.kind }.toSet()
                val swap = kinds.filter { it == TokenKind.DATE || it == TokenKind.TIME }.toSet()
                val merged = if (swap.isNotEmpty()) {
                    // only the when changes: take the old date/time out of the earlier words and say the new one instead
                    var p = prior
                    parser.parse(prior).tokens.filter { it.kind in swap }.sortedByDescending { it.start }
                        .forEach { p = p.removeRange(it.start, it.end) }
                    (p.replace(Regex("\\s{2,}"), " ").trim() + " " + rest).trim()
                } else rest
                text = (text.substring(0, start) + merged).trim()
            }
        }
        return Result(text.replace(Regex("\\s{2,}"), " ").trim(), finished)
    }
}
