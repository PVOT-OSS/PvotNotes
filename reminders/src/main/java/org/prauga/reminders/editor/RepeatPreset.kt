// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.editor

import org.prauga.reminders.R

internal enum class RepeatPreset(val rule: String?, val label: Int) {
    NONE(null, R.string.repeat_none),
    DAILY("FREQ=DAILY", R.string.repeat_daily),
    WEEKDAYS("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", R.string.repeat_weekdays),
    WEEKLY("FREQ=WEEKLY", R.string.repeat_weekly),
    MONTHLY("FREQ=MONTHLY", R.string.repeat_monthly),
    YEARLY("FREQ=YEARLY", R.string.repeat_yearly);

    companion object {
        /** The preset [rrule] means, written the way this app writes it or not; null for none. */
        fun of(rrule: String?): RepeatPreset? {
            if (rrule == null) return NONE
            val parsed = RepeatRule.parse(rrule) ?: return null
            return entries.firstOrNull { preset ->
                preset.rule?.let { RepeatRule.parse(it) } == parsed
            }
        }
    }
}
