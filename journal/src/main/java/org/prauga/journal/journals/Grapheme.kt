// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.journals

import java.text.BreakIterator

/** The first user-perceived character of [text], so a flag or a family emoji stays whole. */
internal fun firstGrapheme(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""
    val characters = BreakIterator.getCharacterInstance().apply { setText(trimmed) }
    val end = characters.following(0)
    return if (end == BreakIterator.DONE) trimmed else trimmed.substring(0, end)
}
