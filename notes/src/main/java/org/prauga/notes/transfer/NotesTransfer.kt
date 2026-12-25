// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.transfer

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component

internal class NotesTransfer(
    private val resolver: ContentResolver,
    private val repository: EntryRepository,
    private val untitled: String,
) {
    /** Writes every note that isn't in Recently deleted into [tree]; returns how many it wrote. */
    suspend fun export(tree: Uri): Int? =
        withContext(Dispatchers.IO) {
            val folder =
                DocumentsContract.buildDocumentUriUsingTree(
                    tree,
                    DocumentsContract.getTreeDocumentId(tree),
                )
            val notes = repository.observeEntries(Component.VJOURNAL).first()
            try {
                notes.count { note ->
                    val file =
                        DocumentsContract.createDocument(
                            resolver,
                            folder,
                            MARKDOWN,
                            note.markdownFileName(untitled),
                        ) ?: return@count false
                    resolver.openOutputStream(file, "wt")?.use {
                        it.write(note.toMarkdown().toByteArray())
                    } != null
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }

    /** Adds a note for each readable file to [collectionId]; returns how many it added. */
    suspend fun import(files: List<Uri>, collectionId: Long): Int =
        withContext(Dispatchers.IO) {
            files.count { uri ->
                val text = read(uri) ?: return@count false
                val parsed = parseMarkdownNote(text, displayName(uri))
                if (parsed.title.isBlank() && parsed.body.isBlank()) return@count false
                repository.save(
                    repository
                        .newEntry(Component.VJOURNAL, collectionId)
                        .copy(
                            summary = parsed.title,
                            description = parsed.body,
                            categories = parsed.tags,
                        )
                )
                true
            }
        }

    private fun read(uri: Uri): String? =
        try {
            resolver.openInputStream(uri)?.use { input ->
                val bytes = input.readNBytesCompat(MAX_BYTES + 1)
                if (bytes.size > MAX_BYTES) null else bytes.decodeToString()
            }
        } catch (_: FileNotFoundException) {
            null
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    private fun displayName(uri: Uri): String =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()

    private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
        val buffer = ByteArray(limit)
        var filled = 0
        while (filled < limit) {
            val read = read(buffer, filled, limit - filled)
            if (read < 0) break
            filled += read
        }
        return buffer.copyOf(filled)
    }

    private companion object {
        const val MARKDOWN = "text/markdown"
        const val MAX_BYTES = 1024 * 1024
    }
}
