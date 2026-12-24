// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.trash

internal sealed interface TrashEvent {
    data class Restore(val id: Long) : TrashEvent

    data class DeleteForever(val id: Long) : TrashEvent

    data object Empty : TrashEvent

    data object Retry : TrashEvent
}
