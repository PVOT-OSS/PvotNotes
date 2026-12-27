// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.list

import org.prauga.notes.notice.NoteNotice

internal sealed interface NoteListEvent {
    data class QuickAdd(val text: String) : NoteListEvent

    data class SetQuery(val query: String) : NoteListEvent

    data class SetSearching(val searching: Boolean) : NoteListEvent

    data class SelectCollection(val collectionId: Long?) : NoteListEvent

    data class SelectCategory(val category: String?) : NoteListEvent

    data object ToggleLayout : NoteListEvent

    data class SetSort(val sort: NoteSort) : NoteListEvent

    data object Retry : NoteListEvent

    data class Undo(val notice: NoteNotice) : NoteListEvent

    data class NoticeShown(val notice: NoteNotice) : NoteListEvent
}
