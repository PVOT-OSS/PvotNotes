// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

internal sealed interface HomeEvent {
    data object Retry : HomeEvent

    data class CreateJournal(val name: String, val icon: String?, val color: Int?) : HomeEvent
}
