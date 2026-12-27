// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), EntryDatabase::class.java)

    @Test
    fun keepsNotesFromVersionOne() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO collections (id, name, color) VALUES (1, 'Notes', NULL)")
            db.execSQL(
                "INSERT INTO entries (id, uid, component, collection_id, summary, description, created," +
                    " last_modified, sequence) VALUES (1, 'u1', 'VJOURNAL', 1, 'Kept', 'body', 0, 0, 0)"
            )
            db.execSQL("INSERT INTO categories (entry_id, name, position) VALUES (1, 'home', 0)")
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT summary, parent_uid, rrule FROM entries WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Kept", c.getString(0))
                assertTrue(c.isNull(1))
                assertTrue(c.isNull(2))
            }
            db.query("SELECT COUNT(*) FROM alarms").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        }
    }

    @Test
    fun keepsNotesFromVersionTwoOutOfTheTrash() {
        helper.createDatabase(DB, 2).use { db ->
            db.execSQL("INSERT INTO collections (id, name, color) VALUES (1, 'Notes', NULL)")
            db.execSQL(
                "INSERT INTO entries (id, uid, component, collection_id, summary, description, created," +
                    " last_modified, sequence) VALUES (1, 'u1', 'VJOURNAL', 1, 'Kept', 'body', 0, 0, 0)"
            )
        }
        helper.runMigrationsAndValidate(DB, 3, true).use { db ->
            db.query("SELECT summary, deleted_at FROM entries WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Kept", c.getString(0))
                assertTrue(c.isNull(1))
            }
        }
    }

    @Test
    fun keepsNotesFromVersionThreeUnpinnedAndUnarchived() {
        helper.createDatabase(DB, 3).use { db ->
            db.execSQL("INSERT INTO collections (id, name, color) VALUES (1, 'Notes', NULL)")
            db.execSQL(
                "INSERT INTO entries (id, uid, component, collection_id, summary, description, created," +
                    " last_modified, sequence) VALUES (1, 'u1', 'VJOURNAL', 1, 'Kept', 'body', 0, 0, 0)"
            )
        }
        helper.runMigrationsAndValidate(DB, 4, true).use { db ->
            db.query("SELECT summary, pinned, archived FROM entries WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Kept", c.getString(0))
                assertEquals(0, c.getInt(1))
                assertEquals(0, c.getInt(2))
            }
        }
    }

    @Test
    fun keepsJournalsFromVersionFourWithoutIcons() {
        helper.createDatabase(DB, 4).use { db ->
            db.execSQL("INSERT INTO collections (id, name, color) VALUES (1, 'Journal', NULL)")
            db.execSQL("INSERT INTO collections (id, name, color) VALUES (2, 'Travel', -16776961)")
            db.execSQL(
                "INSERT INTO entries (id, uid, component, collection_id, summary, description, created," +
                    " last_modified, sequence, pinned, archived) VALUES (1, 'u1', 'VJOURNAL', 2, 'Kept'," +
                    " 'body', 0, 0, 0, 0, 0)"
            )
        }
        helper.runMigrationsAndValidate(DB, 5, true).use { db ->
            db.query("SELECT id, name, color, icon FROM collections ORDER BY id").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Journal", c.getString(1))
                assertTrue(c.isNull(2))
                assertTrue(c.isNull(3))
                assertTrue(c.moveToNext())
                assertEquals("Travel", c.getString(1))
                assertEquals(-16776961, c.getInt(2))
                assertTrue(c.isNull(3))
            }
            db.query("SELECT summary, collection_id FROM entries WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Kept", c.getString(0))
                assertEquals(2, c.getLong(1))
            }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
