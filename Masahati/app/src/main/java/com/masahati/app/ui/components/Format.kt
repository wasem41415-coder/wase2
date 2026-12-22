package com.masahati.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color
import com.masahati.app.ui.theme.MasahatiTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Relative time in Arabic (matches the reference `rel()` helper). */
fun relTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    val min = diff / 60_000
    val hour = diff / 3_600_000
    val day = diff / 86_400_000
    return when {
        min < 1 -> "الآن"
        min < 60 -> "منذ $min دقيقة"
        hour < 24 -> "منذ $hour ساعة"
        day < 30 -> "منذ $day يوم"
        else -> fmtDate(ts)
    }
}

fun fmtDate(ts: Long): String =
    SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date(ts))

fun fmtDateTime(ts: Long): String =
    SimpleDateFormat("d MMMM · hh:mm a", Locale("ar")).format(Date(ts))

fun fmtSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes بايت"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${kb.toInt()} ك.ب"
    return "${(kb / 1024).toInt()} م.ب"
}

/** Plain-text excerpt (strips formatting markers). */
fun plainText(content: String): String =
    content
        .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
        .replace(Regex("__(.+?)__"), "$1")
        .replace(Regex("~~(.+?)~~"), "$1")
        .replace(Regex("==(.+?)=="), "$1")
        .replace(Regex("\\*(.+?)\\*"), "$1")
        .replace(Regex("@\\[([^\\]]+)\\]"), "@$1")
        .replace(Regex("\\s+"), " ")
        .trim()

/**
 * Parses the inline formatting markers into an [AnnotatedString]:
 * **bold**, *italic*, __underline__, ~~strike~~, ==highlight==, @[title] mentions.
 * Mention spans carry the tag "mention" with the title as value.
 */
fun parseFormatted(content: String, highlightColor: Color): AnnotatedString {
    val mentionColor = highlightColor
    return buildAnnotatedString {
        var i = 0
        val n = content.length
        while (i < n) {
            when {
                content.startsWith("**", i) -> {
                    val end = content.indexOf("**", i + 2)
                    if (end > i + 2) {
                        val start = length
                        append(content.substring(i + 2, end))
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                        i = end + 2
                    } else { append(content[i]); i++ }
                }
                content.startsWith("__", i) -> {
                    val end = content.indexOf("__", i + 2)
                    if (end > i + 2) {
                        val start = length
                        append(content.substring(i + 2, end))
                        addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, length)
                        i = end + 2
                    } else { append(content[i]); i++ }
                }
                content.startsWith("~~", i) -> {
                    val end = content.indexOf("~~", i + 2)
                    if (end > i + 2) {
                        val start = length
                        append(content.substring(i + 2, end))
                        addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
                        i = end + 2
                    } else { append(content[i]); i++ }
                }
                content.startsWith("==", i) -> {
                    val end = content.indexOf("==", i + 2)
                    if (end > i + 2) {
                        val start = length
                        append(content.substring(i + 2, end))
                        addStyle(
                            SpanStyle(background = highlightColor.copy(alpha = 0.35f)),
                            start, length
                        )
                        i = end + 2
                    } else { append(content[i]); i++ }
                }
                content[i] == '@' && i + 1 < n && content[i + 1] == '[' -> {
                    val end = content.indexOf(']', i + 2)
                    if (end > i + 2) {
                        val title = content.substring(i + 2, end)
                        val start = length
                        append("@$title")
                        addStyle(
                            SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold),
                            start, length
                        )
                        addStringAnnotation("mention", title, start, length)
                        i = end + 1
                    } else { append(content[i]); i++ }
                }
                content[i] == '*' -> {
                    val end = content.indexOf('*', i + 1)
                    if (end > i + 1) {
                        val start = length
                        append(content.substring(i + 1, end))
                        addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                        i = end + 1
                    } else { append(content[i]); i++ }
                }
                else -> { append(content[i]); i++ }
            }
        }
    }
}

/** Wraps the selection in [text] with [marker] (toolbar formatting). */
fun wrapSelection(text: String, start: Int, end: Int, marker: String): Pair<String, Int> {
    if (start < 0 || end <= start || end > text.length) return text to start
    val selected = text.substring(start, end)
    val already = selected.startsWith(marker) && selected.endsWith(marker) && selected.length > marker.length * 2
    return if (already) {
        val unwrapped = selected.removePrefix(marker).removeSuffix(marker)
        (text.substring(0, start) + unwrapped + text.substring(end)) to (start + unwrapped.length)
    } else {
        val wrapped = marker + selected + marker
        (text.substring(0, start) + wrapped + text.substring(end)) to (start + wrapped.length)
    }
}
