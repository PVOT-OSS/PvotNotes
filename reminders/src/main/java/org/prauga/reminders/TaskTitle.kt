// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

internal fun taskTitle(summary: String, untitled: String): String =
    summary.trim().ifEmpty { untitled }

@Composable
internal fun taskTitle(summary: String): String =
    taskTitle(summary, stringResource(R.string.untitled_reminder))
