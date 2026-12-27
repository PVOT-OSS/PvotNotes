// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.journals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import org.prauga.notes.core.ui.AppDimens

/** A journal's emoji, or its colour as a dot; decorative, since its name is always beside it. */
@Composable
internal fun JournalMark(
    icon: String?,
    color: Int?,
    modifier: Modifier = Modifier,
    dotSize: Dp = AppDimens.IconL,
    style: TextStyle = MaterialTheme.typography.titleLarge,
) {
    if (icon.isNullOrEmpty()) {
        Box(
            modifier
                .size(dotSize)
                .background(color?.let(::Color) ?: MaterialTheme.colorScheme.outline, CircleShape)
                .clearAndSetSemantics {}
        )
    } else {
        Text(icon, style = style, modifier = modifier.clearAndSetSemantics {})
    }
}
