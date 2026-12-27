// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.editor

import android.icu.text.ListFormatter
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import org.prauga.reminders.R

@Composable
internal fun repeatLabel(rrule: String?, preset: RepeatPreset?): String {
    preset?.let {
        return stringResource(it.label)
    }
    val rule = rrule?.let { RepeatRule.parse(it) } ?: return stringResource(R.string.repeat_custom)
    val locale = LocalConfiguration.current.locales[0]
    val every =
        when (rule.frequency) {
            Frequency.DAILY -> R.plurals.repeat_every_days
            Frequency.WEEKLY -> R.plurals.repeat_every_weeks
            Frequency.MONTHLY -> R.plurals.repeat_every_months
            Frequency.YEARLY -> R.plurals.repeat_every_years
        }
    var label = pluralStringResource(every, rule.interval, rule.interval)
    if (rule.days.isNotEmpty()) {
        val days =
            ListFormatter.getInstance(locale)
                .format(rule.days.map { it.getDisplayName(TextStyle.SHORT, locale) })
        label = stringResource(R.string.repeat_on_days, label, days)
    }
    rule.count?.let { label = pluralStringResource(R.plurals.repeat_times, it, label, it) }
    rule.until?.let {
        val date =
            DateTimeFormatter.ofPattern(
                    DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"),
                    locale,
                )
                .format(it)
        label = stringResource(R.string.repeat_until, label, date)
    }
    return label
}
