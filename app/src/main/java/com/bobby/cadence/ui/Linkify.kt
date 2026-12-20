package com.bobby.cadence.ui

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle

/** Finds web links, email addresses and phone numbers in free text (notes), so they can be tapped. */
object Linkify {
    data class Span(val start: Int, val end: Int, val uri: String)

    private val url = Regex("""https?://[^\s<>"]+[^\s<>".,;:!?)\]]""")
    private val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val phone = Regex("""(?<![\w@/.])\+?\d[\d ()\-]{7,16}\d(?![\w@])""")

    fun find(text: String): List<Span> {
        val out = mutableListOf<Span>()
        fun free(r: IntRange) = out.none { it.start <= r.last && r.first < it.end }
        url.findAll(text).forEach { out += Span(it.range.first, it.range.last + 1, it.value) }
        email.findAll(text).forEach { if (free(it.range)) out += Span(it.range.first, it.range.last + 1, "mailto:" + it.value) }
        phone.findAll(text).forEach {
            val digits = it.value.filter { c -> c.isDigit() }
            if (digits.length in 8..15 && free(it.range)) out += Span(it.range.first, it.range.last + 1, "tel:" + (if (it.value.trim().startsWith("+")) "+" else "") + digits)
        }
        return out.sortedBy { it.start }
    }
}

@Composable
fun LinkedText(text: String, color: androidx.compose.ui.graphics.Color, linkColor: androidx.compose.ui.graphics.Color, maxLines: Int, modifier: Modifier = Modifier) {
    val handler = LocalUriHandler.current
    val spans = remember(text) { Linkify.find(text) }
    val annotated = remember(text, color, linkColor) {
        buildAnnotatedString {
            var at = 0
            spans.forEach { sp ->
                append(text.substring(at, sp.start))
                pushStringAnnotation("uri", sp.uri)
                withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) { append(text.substring(sp.start, sp.end)) }
                pop()
                at = sp.end
            }
            append(text.substring(at))
        }
    }
    ClickableText(
        annotated, modifier = modifier,
        style = MaterialTheme.typography.bodyMedium.copy(color = color),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        onClick = { off -> annotated.getStringAnnotations("uri", off, off).firstOrNull()?.let { try { handler.openUri(it.item) } catch (e: Exception) {} } },
    )
}
