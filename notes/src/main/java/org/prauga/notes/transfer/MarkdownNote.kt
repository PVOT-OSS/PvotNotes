// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.transfer

import org.prauga.notes.core.model.Entry

/** A note as read from a Markdown file. */
internal data class MarkdownNote(val title: String, val body: String, val tags: List<String>)

/**
 * The note as Markdown with a small front matter block (title and tags), the form most Markdown
 * editors and note apps read.
 */
internal fun Entry.toMarkdown(): String = buildString {
    append(FENCE).append('\n')
    append("title: ").append(quoted(summary.trim())).append('\n')
    if (categories.isNotEmpty()) {
        append("tags: [").append(categories.joinToString(", ") { quoted(it) }).append("]\n")
    }
    append(FENCE).append('\n')
    if (description.isNotEmpty()) append('\n').append(description.trimEnd()).append('\n')
}

/**
 * Reads front matter when the file has it; otherwise a leading `# ` heading is the title. Without
 * either, the file name stands in for the title.
 */
internal fun parseMarkdownNote(text: String, fileName: String): MarkdownNote {
    val lines = text.replace("\r\n", "\n").lines()
    val fallbackTitle = fileName.substringBeforeLast('.').trim()
    if (lines.firstOrNull()?.trim() == FENCE) {
        val end = lines.drop(1).indexOfFirst { it.trim() == FENCE }
        if (end >= 0) {
            val header = lines.subList(1, end + 1)
            val body = lines.drop(end + 2).joinToString("\n").trim('\n')
            val title = header.value("title") ?: fallbackTitle
            val tags = header.value("tags")?.let(::parseList).orEmpty()
            return MarkdownNote(title, body, tags)
        }
    }
    val heading = lines.indexOfFirst { it.isNotBlank() }
    if (heading >= 0 && lines[heading].startsWith("# ")) {
        val body = lines.drop(heading + 1).joinToString("\n").trim('\n')
        return MarkdownNote(lines[heading].removePrefix("# ").trim(), body, emptyList())
    }
    return MarkdownNote(fallbackTitle, text.trim('\n'), emptyList())
}

/** A file name for the note: its title without characters file systems refuse. */
internal fun Entry.markdownFileName(fallback: String): String {
    val base = summary.trim().replace(Unsafe, " ").replace(Spaces, " ").trim().take(MAX_NAME)
    return "${base.ifEmpty { fallback }}.md"
}

private fun List<String>.value(key: String): String? =
    firstOrNull { it.startsWith("$key:") }?.substringAfter(':')?.trim()?.let(::unquoted)

private fun parseList(value: String): List<String> =
    value.removePrefix("[").removeSuffix("]").split(',').map { unquoted(it.trim()) }.filter {
        it.isNotEmpty()
    }

private fun quoted(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

private fun unquoted(value: String): String =
    if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
        value.substring(1, value.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
    } else {
        value
    }

private const val FENCE = "---"
private const val MAX_NAME = 80
private val Unsafe = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
private val Spaces = Regex("\\s+")
