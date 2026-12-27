// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import kotlinx.coroutines.delay
import org.prauga.notes.core.model.EntryNotFoundException

/**
 * A screen's content for [state], drawn inside the screen's own scaffold so its bars and actions
 * stay while the content is pending or failed. An [EntryNotFoundException] shows [notFoundMessage]
 * instead of a retry, since trying again can't bring the entry back.
 */
@Composable
fun <T> StateContent(
    state: UiState<T>,
    padding: PaddingValues,
    errorTitle: String,
    errorMessage: String,
    onRetry: () -> Unit,
    notFoundMessage: String? = null,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        is UiState.Success -> content(state.data)
        UiState.Loading -> Centered(padding) { DelayedLoading() }
        is UiState.Error ->
            Centered(padding) {
                if (state.cause is EntryNotFoundException && notFoundMessage != null) {
                    PvotEmptyContent(message = notFoundMessage)
                } else {
                    PvotErrorContent(title = errorTitle, message = errorMessage, onRetry = onRetry)
                }
            }
    }
}

// Most loads finish within a frame or two: a spinner shown at once would only flash while the
// screen
// slides in, so it waits and then fades in.
@Composable
private fun DelayedLoading() {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_DELAY_MS)
        show = true
    }
    AnimatedVisibility(visible = show, enter = fadeIn()) { PvotLoadingContent() }
}

private const val LOADING_DELAY_MS = 300L

@Composable
private fun Centered(padding: PaddingValues, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { content() }
}
