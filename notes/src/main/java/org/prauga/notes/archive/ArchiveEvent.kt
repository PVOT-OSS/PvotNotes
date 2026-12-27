// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.archive

import org.prauga.notes.notice.NoteNotice

internal sealed interface ArchiveEvent {
    data class Unarchive(val id: Long) : ArchiveEvent

    data class Rearchive(val id: Long) : ArchiveEvent

    data class RestoreTrashed(val id: Long) : ArchiveEvent

    data class NoticeShown(val notice: NoteNotice) : ArchiveEvent

    data object Retry : ArchiveEvent
}
