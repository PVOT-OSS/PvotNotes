// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.prauga.journal.feed.moment
import org.prauga.notes.core.model.Entry

/** An entry's title, else its first line of text, else its date. */
@Composable
internal fun entryTitle(entry: Entry): String {
    val locale = LocalConfiguration.current.locales[0]
    return entry.summary.ifBlank {
        entry.description.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
            ?: DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
                .withLocale(locale)
                .format(entry.moment(ZoneId.systemDefault()))
    }
}
