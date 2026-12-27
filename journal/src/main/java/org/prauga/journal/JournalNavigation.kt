// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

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
import org.prauga.journal.editor.EntryEditorScreen
import org.prauga.journal.editor.EntryEditorViewModel
import org.prauga.journal.feed.FeedScreen
import org.prauga.journal.feed.FeedViewModel
import org.prauga.journal.home.HomeScreen
import org.prauga.journal.home.HomeViewModel
import org.prauga.journal.settings.SettingsScreen
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.ui.trash.RecentlyDeletedScreen
import org.prauga.notes.core.ui.trash.RecentlyDeletedTexts
import org.prauga.notes.core.ui.trash.RecentlyDeletedViewModel

@Serializable internal data object Home : NavKey

/** A journal's entries, or every journal's when [journalId] is null. */
@Serializable internal data class Feed(val journalId: Long? = null) : NavKey

/**
 * [date] (ISO) is the day a new entry is for; [image] a shared image's content URI; [journalId] the
 * journal a new entry goes to, when it still exists.
 */
@Serializable
internal data class EntryEditor(
    val id: Long = 0,
    val title: String = "",
    val text: String = "",
    val date: String? = null,
    val image: String? = null,
    val journalId: Long? = null,
) : NavKey

@Serializable internal data object Trash : NavKey

@Serializable internal data object Settings : NavKey

@Composable
internal fun JournalNavigation(request: EntryEditor?, onRequestHandled: () -> Unit) {
    val backStack = rememberNavBackStack(Home)
    val container = LocalContext.current.appContainer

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
                entry<Home> {
                    HomeScreen(
                        viewModel =
                            viewModel { HomeViewModel(container.repository, container.journals) },
                        onOpenJournal = { backStack.add(Feed(it)) },
                        onNewEntry = { backStack.add(EntryEditor()) },
                        onOpenTrash = { backStack.add(Trash) },
                        onOpenSettings = { backStack.add(Settings) },
                    )
                }
                entry<Feed> { key ->
                    FeedScreen(
                        viewModel =
                            viewModel {
                                FeedViewModel(
                                    container.repository,
                                    container.preferences,
                                    container.journals,
                                    key.journalId,
                                    container.notices,
                                    createSavedStateHandle(),
                                )
                            },
                        fileOf = container.attachments::file,
                        onOpenEntry = { backStack.add(EntryEditor(id = it)) },
                        onNewEntry = { day ->
                            backStack.add(
                                EntryEditor(date = day?.toString(), journalId = key.journalId)
                            )
                        },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Settings> { SettingsScreen(onBack = { backStack.removeLastOrNull() }) }
                entry<Trash> {
                    RecentlyDeletedScreen(
                        viewModel =
                            viewModel {
                                RecentlyDeletedViewModel(
                                    container.repository,
                                    Component.VJOURNAL,
                                    beforeDeleteForever = { entries ->
                                        container.attachments.delete(
                                            entries.flatMap { it.attachments }
                                        )
                                    },
                                )
                            },
                        texts = TrashTexts,
                        titleOf = { entryTitle(it) },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<EntryEditor> { key ->
                    EntryEditorScreen(
                        viewModel =
                            viewModel {
                                EntryEditorViewModel(
                                    container.repository,
                                    container.attachments,
                                    key,
                                    container.journals,
                                    container.applicationScope,
                                    container.notices,
                                    createSavedStateHandle(),
                                )
                            },
                        fileOf = container.attachments::file,
                        onClose = { backStack.removeLastOrNull() },
                    )
                }
            },
    )
}

private val TrashTexts =
    RecentlyDeletedTexts(
        explanation = R.string.trash_explanation,
        empty = R.string.no_deleted_entries,
        emptyAllTitle = R.string.empty_trash_title,
        emptyAllMessage = R.plurals.empty_trash_message,
        restored = R.string.entry_restored,
    )
