// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.prauga.notes.core.data.EntryDatabase
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.notice.NoteNotices
import org.prauga.notes.transfer.NotesTransfer

internal class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob())
    val preferences = NotesPreferences(context.getSharedPreferences("notes", Context.MODE_PRIVATE))
    val notices = NoteNotices()
    val defaultCollectionName: String = context.getString(R.string.default_collection)
    val repository: EntryRepository by lazy {
        EntryRepository(EntryDatabase.create(context, "notes.db"))
    }
    val transfer: NotesTransfer by lazy {
        NotesTransfer(
            context.contentResolver,
            repository,
            context.getString(R.string.untitled_note),
        )
    }
}
