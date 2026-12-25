// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.archive

internal sealed interface ArchiveEvent {
    data class Unarchive(val id: Long) : ArchiveEvent

    data object Retry : ArchiveEvent
}
