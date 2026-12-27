// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.applock.PvotAppLock
import com.prauga.pvot.applock.PvotAppLockSettings
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlinx.coroutines.flow.Flow
import org.prauga.notes.R

@Composable
internal fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val running by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    TransferMessages(viewModel.messages, snackbar)
    val exportTo =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
            if (folder != null) viewModel.onEvent(SettingsEvent.Export(folder))
        }
    val importFrom =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
            viewModel.onEvent(SettingsEvent.Import(it))
        }
    val listState = rememberLazyListState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.settings),
                onBack = onBack,
                compact = rememberPvotTopBarCompact(listState),
            )
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = PvotSpacing.L,
                    end = PvotSpacing.L,
                    top = padding.calculateTopPadding() + PvotSpacing.S,
                    bottom = padding.calculateBottomPadding() + PvotSpacing.L,
                ),
        ) {
            item {
                PvotListGroup(title = stringResource(R.string.markdown_files)) {
                    item {
                        PvotPreferenceRow(
                            title = stringResource(R.string.export_markdown),
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_upload),
                                    contentDescription = null,
                                )
                            },
                            summary =
                                stringResource(
                                    if (running == Transfer.EXPORTING) R.string.exporting
                                    else R.string.export_markdown_summary
                                ),
                            enabled = running == null,
                            onClick = { exportTo.launch(null) },
                        )
                    }
                    item {
                        PvotPreferenceRow(
                            title = stringResource(R.string.import_markdown),
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_download),
                                    contentDescription = null,
                                )
                            },
                            summary =
                                stringResource(
                                    if (running == Transfer.IMPORTING) R.string.importing
                                    else R.string.import_markdown_summary
                                ),
                            enabled = running == null,
                            onClick = { importFrom.launch(MarkdownTypes) },
                        )
                    }
                }
            }
            item {
                PvotAppLockSettings(
                    lock = PvotAppLock.get(LocalContext.current),
                    title = stringResource(R.string.privacy),
                    modifier = Modifier.padding(top = PvotSpacing.L),
                )
            }
        }
    }
}

@Composable
private fun TransferMessages(messages: Flow<SettingsMessage>, snackbar: SnackbarHostState) {
    val resources = LocalResources.current
    LaunchedEffect(messages) {
        messages.collect { message ->
            val text =
                when (message) {
                    is SettingsMessage.Exported ->
                        resources.getQuantityString(
                            R.plurals.exported,
                            message.count,
                            message.count,
                        )
                    SettingsMessage.ExportFailed -> resources.getString(R.string.export_failed)
                    is SettingsMessage.Imported ->
                        when {
                            message.count == 0 -> resources.getString(R.string.import_failed)
                            message.unreadable == 0 ->
                                resources.getQuantityString(
                                    R.plurals.imported,
                                    message.count,
                                    message.count,
                                )
                            else ->
                                resources.getQuantityString(
                                    R.plurals.imported_some_unreadable,
                                    message.count + message.unreadable,
                                    message.count,
                                    message.count + message.unreadable,
                                )
                        }
                }
            snackbar.showSnackbar(text)
        }
    }
}

private val MarkdownTypes = arrayOf("text/markdown", "text/x-markdown", "text/plain")
