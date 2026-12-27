// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.prauga.pvot.designsystem.motion.PvotPageTransitions
import kotlinx.serialization.Serializable
import org.prauga.notes.archive.ArchiveScreen
import org.prauga.notes.archive.ArchiveViewModel
import org.prauga.notes.collections.CollectionsScreen
import org.prauga.notes.collections.CollectionsViewModel
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.ui.trash.RecentlyDeletedScreen
import org.prauga.notes.core.ui.trash.RecentlyDeletedTexts
import org.prauga.notes.core.ui.trash.RecentlyDeletedViewModel
import org.prauga.notes.editor.NoteEditorScreen
import org.prauga.notes.editor.NoteEditorViewModel
import org.prauga.notes.list.NoteListScreen
import org.prauga.notes.list.NoteListViewModel
import org.prauga.notes.settings.SettingsScreen
import org.prauga.notes.settings.SettingsViewModel

@Serializable internal data object NoteList : NavKey

@Serializable
internal data class NoteEditor(
    val id: Long = 0,
    val title: String = "",
    val text: String = "",
    val collectionId: Long = 0,
) : NavKey

@Serializable internal data object Collections : NavKey

@Serializable internal data object Trash : NavKey

@Serializable internal data object Archive : NavKey

@Serializable internal data object Settings : NavKey

@Composable
internal fun NotesNavigation(request: NoteEditor?, onRequestHandled: () -> Unit) {
    val backStack = rememberNavBackStack(NoteList)
    val container = LocalContext.current.appContainer
    val repository = container.repository

    LaunchedEffect(request) {
        if (request != null) {
            backStack.add(request)
            onRequestHandled()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        transitionSpec = { PvotPageTransitions.push() },
        popTransitionSpec = { PvotPageTransitions.pop() },
        predictivePopTransitionSpec = { PvotPageTransitions.pop() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<NoteList> {
                    NoteListScreen(
                        viewModel =
                            viewModel {
                                NoteListViewModel(
                                    repository,
                                    container.preferences,
                                    container.defaultCollectionName,
                                    container.notices,
                                )
                            },
                        onOpenNote = { backStack.add(NoteEditor(id = it)) },
                        onNewNote = { backStack.add(NoteEditor(collectionId = it ?: 0)) },
                        onOpenCollections = { backStack.add(Collections) },
                        onOpenArchive = { backStack.add(Archive) },
                        onOpenTrash = { backStack.add(Trash) },
                        onOpenSettings = { backStack.add(Settings) },
                    )
                }
                entry<Collections> {
                    CollectionsScreen(
                        viewModel = viewModel { CollectionsViewModel(repository) },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Settings> {
                    SettingsScreen(
                        viewModel =
                            viewModel {
                                SettingsViewModel(
                                    repository,
                                    container.transfer,
                                    container.defaultCollectionName,
                                )
                            },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Archive> {
                    ArchiveScreen(
                        viewModel = viewModel { ArchiveViewModel(repository, container.notices) },
                        onBack = { backStack.removeLastOrNull() },
                        onOpenNote = { backStack.add(NoteEditor(id = it)) },
                    )
                }
                entry<Trash> {
                    RecentlyDeletedScreen(
                        viewModel =
                            viewModel { RecentlyDeletedViewModel(repository, Component.VJOURNAL) },
                        texts = TrashTexts,
                        titleOf = { it.displayTitle() },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<NoteEditor> { key ->
                    NoteEditorScreen(
                        viewModel =
                            viewModel {
                                NoteEditorViewModel(
                                    repository,
                                    key,
                                    container.defaultCollectionName,
                                    container.applicationScope,
                                    container.notices,
                                    createSavedStateHandle(),
                                )
                            },
                        onClose = { backStack.removeLastOrNull() },
                    )
                }
            },
    )
}

private val TrashTexts =
    RecentlyDeletedTexts(
        explanation = R.string.trash_explanation,
        empty = R.string.no_deleted_notes,
        emptyAllTitle = R.string.empty_trash_title,
        emptyAllMessage = R.plurals.empty_trash_message,
        restored = R.string.note_restored,
    )
