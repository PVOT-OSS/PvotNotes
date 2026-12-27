// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.transfer.NotesTransfer

internal class SettingsViewModel(
    private val repository: EntryRepository,
    private val transfer: NotesTransfer,
    private val defaultCollectionName: String,
) : ViewModel() {
    private val running = MutableStateFlow<Transfer?>(null)
    val state: StateFlow<Transfer?> = running.asStateFlow()

    private val messageChannel = Channel<SettingsMessage>(Channel.BUFFERED)
    val messages: Flow<SettingsMessage> = messageChannel.receiveAsFlow()

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.Export -> export(event.folder)
            is SettingsEvent.Import -> import(event.files)
        }
    }

    private fun export(folder: Uri) {
        if (running.value != null) return
        running.value = Transfer.EXPORTING
        viewModelScope.launch {
            val written = transfer.export(folder)
            running.value = null
            messageChannel.send(
                written?.let { SettingsMessage.Exported(it) } ?: SettingsMessage.ExportFailed
            )
        }
    }

    private fun import(files: List<Uri>) {
        if (files.isEmpty() || running.value != null) return
        running.value = Transfer.IMPORTING
        viewModelScope.launch {
            val collection = repository.defaultCollection(defaultCollectionName).id
            val imported = transfer.import(files, collection)
            running.value = null
            messageChannel.send(SettingsMessage.Imported(imported, files.size - imported))
        }
    }
}
