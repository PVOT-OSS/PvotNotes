// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.editor

import org.prauga.notes.core.model.Attachment

internal sealed interface EntryEditorEffect {
    data object Closed : EntryEditorEffect

    data class PhotoRemoved(val attachment: Attachment, val index: Int) : EntryEditorEffect

    data class PhotosNotAdded(val count: Int) : EntryEditorEffect
}
