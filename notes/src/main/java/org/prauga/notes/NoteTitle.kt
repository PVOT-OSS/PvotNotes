// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.prauga.notes.core.model.Entry

@Composable
internal fun Entry.displayTitle(): String =
    summary.ifBlank { description.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }
        .ifBlank { stringResource(R.string.untitled_note) }
