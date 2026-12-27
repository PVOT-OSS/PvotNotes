// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.database.sqlite.SQLiteException
import android.graphics.drawable.Icon
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.ui.trash.TrashPolicy
import timber.log.Timber

class JournalApplication : Application() {
    internal val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            Timber.plant(Timber.DebugTree())
        val newEntry =
            ShortcutInfo.Builder(this, SHORTCUT_NEW_ENTRY)
                .setShortLabel(getString(R.string.new_entry))
                .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(
                    Intent(MainActivity.ACTION_NEW_ENTRY).setClass(this, MainActivity::class.java)
                )
                .build()
        getSystemService(ShortcutManager::class.java)?.dynamicShortcuts = listOf(newEntry)
        container.applicationScope.launch { purgeTrash() }
    }

    private suspend fun purgeTrash() {
        val repository = container.repository
        try {
            val cutoff = Instant.now().minus(TrashPolicy.KeepFor)
            val expired =
                repository.observeDeleted(Component.VJOURNAL).first().filter {
                    it.deletedAt?.isBefore(cutoff) == true
                }
            container.attachments.delete(expired.flatMap { it.attachments })
            expired.forEach { repository.delete(it.id) }
        } catch (e: SQLiteException) {
            Timber.e(e, "Couldn't purge old deleted entries")
        }
    }

    companion object {
        const val SHORTCUT_NEW_ENTRY = "new_entry"
    }
}

internal val Context.appContainer: AppContainer
    get() = (applicationContext as JournalApplication).container
