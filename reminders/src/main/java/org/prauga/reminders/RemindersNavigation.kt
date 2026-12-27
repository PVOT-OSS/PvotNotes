// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders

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
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.ui.trash.RecentlyDeletedScreen
import org.prauga.notes.core.ui.trash.RecentlyDeletedTexts
import org.prauga.notes.core.ui.trash.RecentlyDeletedViewModel
import org.prauga.reminders.editor.TaskEditorScreen
import org.prauga.reminders.editor.TaskEditorViewModel
import org.prauga.reminders.list.TaskListScreen
import org.prauga.reminders.list.TaskListViewModel
import org.prauga.reminders.settings.SettingsScreen

@Serializable internal data object TaskList : NavKey

@Serializable
internal data class TaskEditor(val id: Long = 0, val title: String = "", val text: String = "") :
    NavKey

@Serializable internal data object Trash : NavKey

@Serializable internal data object Settings : NavKey

/**
 * Shows the editor [request] asks for without stacking a second copy of one already open: a
 * notification or shortcut can repeat a request the back stack already holds.
 */
internal fun openEditor(backStack: MutableList<NavKey>, request: TaskEditor) {
    if (backStack.lastOrNull() == request) return
    val open =
        if (request.id == 0L) -1
        else backStack.indexOfLast { it is TaskEditor && it.id == request.id }
    if (open < 0) {
        backStack.add(request)
    } else {
        while (backStack.size > open + 1) backStack.removeAt(backStack.lastIndex)
    }
}

@Composable
internal fun RemindersNavigation(request: TaskEditor?, onRequestHandled: () -> Unit) {
    val backStack = rememberNavBackStack(TaskList)
    val container = LocalContext.current.appContainer

    LaunchedEffect(request) {
        if (request != null) {
            openEditor(backStack, request)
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
                entry<TaskList> {
                    TaskListScreen(
                        viewModel =
                            viewModel {
                                TaskListViewModel(
                                    container.repository,
                                    container.defaultCollectionName,
                                    container.trash,
                                    container.notices,
                                )
                            },
                        onOpenTask = { backStack.add(TaskEditor(id = it)) },
                        onNewTask = { backStack.add(TaskEditor()) },
                        onOpenTrash = { backStack.add(Trash) },
                        onOpenSettings = { backStack.add(Settings) },
                    )
                }
                entry<Trash> {
                    RecentlyDeletedScreen(
                        viewModel =
                            viewModel {
                                RecentlyDeletedViewModel(
                                    container.repository,
                                    Component.VTODO,
                                    onRestored = { container.scheduler.sync() },
                                )
                            },
                        texts = TrashTexts,
                        titleOf = { taskTitle(it.summary) },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Settings> { SettingsScreen(onBack = { backStack.removeLastOrNull() }) }
                entry<TaskEditor> { key ->
                    TaskEditorScreen(
                        viewModel =
                            viewModel {
                                TaskEditorViewModel(
                                    container.repository,
                                    key,
                                    container.defaultCollectionName,
                                    container.applicationScope,
                                    container.trash,
                                    container.notices,
                                    createSavedStateHandle(),
                                )
                            },
                        canNotify = container.notifier::canNotify,
                        canScheduleExact = container.scheduler::canScheduleExact,
                        onClose = { backStack.removeLastOrNull() },
                    )
                }
            },
    )
}

private val TrashTexts =
    RecentlyDeletedTexts(
        explanation = R.string.trash_explanation,
        empty = R.string.no_deleted_tasks,
        emptyAllTitle = R.string.empty_trash_title,
        emptyAllMessage = R.plurals.empty_trash_message,
        restored = R.string.task_restored,
    )
