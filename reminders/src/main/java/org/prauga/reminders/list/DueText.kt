// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.list

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import java.util.Locale
import org.prauga.reminders.R

/**
 * Words and date patterns for due labels: from resources and the locale in the app, fixed in tests.
 * [dateTime] joins a day and a time, as `%1$s` and `%2$s`.
 */
internal data class DueText(
    val today: String,
    val tomorrow: String,
    val yesterday: String,
    val weekdayDate: String,
    val fullDate: String,
    val dateTime: String,
)

internal fun dueText(resources: Resources, locale: Locale): DueText =
    DueText(
        today = resources.getString(R.string.today),
        tomorrow = resources.getString(R.string.tomorrow),
        yesterday = resources.getString(R.string.yesterday),
        weekdayDate = DateFormat.getBestDateTimePattern(locale, "EEEdMMM"),
        fullDate = DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"),
        dateTime = resources.getString(R.string.due_date_time),
    )

@Composable
internal fun rememberDueText(): DueText {
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(resources, locale) { dueText(resources, locale) }
}
