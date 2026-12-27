// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.theme.PvotShapes
import com.prauga.pvot.designsystem.theme.PvotSpacing

/**
 * A tag as `#name`. With [onRemove] it ends in a remove button, the only part that removes it, so a
 * tap on the tag itself never does.
 */
@Composable
fun TagChip(name: String, modifier: Modifier = Modifier, onRemove: (() -> Unit)? = null) {
    Row(
        modifier =
            modifier
                .heightIn(
                    min = if (onRemove != null) AppDimens.TouchTarget else AppDimens.TagHeight
                )
                .background(MaterialTheme.colorScheme.secondaryContainer, PvotShapes.Pill)
                .padding(
                    start = PvotSpacing.M,
                    end = if (onRemove != null) PvotSpacing.XS else PvotSpacing.M,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.ui_tag, name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        if (onRemove != null) {
            Box(
                modifier =
                    Modifier.size(AppDimens.TouchTarget)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ui_ic_close),
                    contentDescription = stringResource(R.string.ui_remove_tag, name),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(AppDimens.IconS),
                )
            }
        }
    }
}
