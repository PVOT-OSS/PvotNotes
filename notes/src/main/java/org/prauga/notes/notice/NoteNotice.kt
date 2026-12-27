// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.notice

internal sealed interface NoteNotice {
    val id: Long

    data class Trashed(override val id: Long) : NoteNotice

    data class Archived(override val id: Long) : NoteNotice
}
