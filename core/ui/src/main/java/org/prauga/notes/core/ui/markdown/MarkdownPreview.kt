// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.markdown

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import org.prauga.notes.core.ui.R

/**
 * A read-only preview of [markdown] for a card: the same formatting as [MarkdownText], laid out as
 * a single text with checkboxes as inline icons, so a list of cards measures one text per card
 * rather than one per block.
 */
@Composable
fun MarkdownPreview(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines: Int = PREVIEW_LINES,
) {
    val colors = MaterialTheme.colorScheme
    val labels =
        TaskLabels(stringResource(R.string.ui_task_done), stringResource(R.string.ui_task_open))
    val text =
        remember(markdown, color, colors.primary, colors.surfaceVariant, labels) {
            previewText(
                MarkdownParser.parse(markdown),
                color,
                colors.primary,
                colors.surfaceVariant,
                labels,
            )
        }
    val checkboxTint = color
    val inline =
        remember(checkboxTint) {
            mapOf(
                CHECKED to checkbox(R.drawable.ui_ic_check_box, checkboxTint),
                UNCHECKED to checkbox(R.drawable.ui_ic_check_box_outline, checkboxTint),
            )
        }
    Text(
        text = text,
        inlineContent = inline,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

private fun checkbox(icon: Int, tint: Color) =
    InlineTextContent(Placeholder(1.2.em, 1.2.em, PlaceholderVerticalAlign.TextCenter)) {
        Icon(painterResource(icon), contentDescription = null, tint = tint)
    }

private fun previewText(
    blocks: List<MarkdownBlock>,
    color: Color,
    accent: Color,
    codeBackground: Color,
    labels: TaskLabels,
): AnnotatedString = buildAnnotatedString {
    blocks.forEachIndexed { index, block ->
        if (index > 0) append('\n')
        when (block) {
            is MarkdownBlock.Heading ->
                withStyleSpan(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(MarkdownParser.parseInline(block.text), accent, codeBackground)
                }
            is MarkdownBlock.Paragraph ->
                append(MarkdownParser.parseInline(block.text), accent, codeBackground)
            is MarkdownBlock.Bullet -> {
                append(INDENT.repeat(block.indent) + "•  ")
                append(MarkdownParser.parseInline(block.text), accent, codeBackground)
            }
            is MarkdownBlock.Numbered -> {
                append(INDENT.repeat(block.indent) + "${block.number}  ")
                append(MarkdownParser.parseInline(block.text), accent, codeBackground)
            }
            is MarkdownBlock.Task -> {
                append(INDENT.repeat(block.indent))
                appendInlineContent(
                    if (block.checked) CHECKED else UNCHECKED,
                    if (block.checked) labels.done else labels.open,
                )
                append("  ")
                val done =
                    SpanStyle(
                        color = color.copy(alpha = DONE_ALPHA),
                        textDecoration = TextDecoration.LineThrough,
                    )
                if (block.checked) {
                    withStyleSpan(done) {
                        append(MarkdownParser.parseInline(block.text), accent, codeBackground)
                    }
                } else {
                    append(MarkdownParser.parseInline(block.text), accent, codeBackground)
                }
            }
            is MarkdownBlock.Quote -> {
                withStyleSpan(SpanStyle(color = accent)) { append("▍ ") }
                withStyleSpan(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(MarkdownParser.parseInline(block.text), accent, codeBackground)
                }
            }
            is MarkdownBlock.Code ->
                withStyleSpan(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                ) {
                    append(block.text)
                }
            MarkdownBlock.Rule -> append("—")
        }
    }
}

private inline fun AnnotatedString.Builder.withStyleSpan(
    style: SpanStyle,
    block: AnnotatedString.Builder.() -> Unit,
) {
    val index = pushStyle(style)
    block()
    pop(index)
}

private data class TaskLabels(val done: String, val open: String)

private const val PREVIEW_LINES = 8
private const val INDENT = "    "
private const val DONE_ALPHA = 0.55f
private const val CHECKED = "checked"
private const val UNCHECKED = "unchecked"
