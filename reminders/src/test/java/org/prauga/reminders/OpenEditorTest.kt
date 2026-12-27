// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenEditorTest {
    private fun stack(vararg keys: NavKey) = mutableListOf<NavKey>(TaskList, *keys)

    @Test
    fun `a new request opens on top`() {
        val backStack = stack()
        openEditor(backStack, TaskEditor(id = 3))
        assertEquals(stack(TaskEditor(id = 3)), backStack)
    }

    @Test
    fun `a request equal to the open editor is not stacked again`() {
        val backStack = stack(TaskEditor())
        openEditor(backStack, TaskEditor())
        assertEquals(stack(TaskEditor()), backStack)
        val open = stack(TaskEditor(id = 3))
        openEditor(open, TaskEditor(id = 3))
        assertEquals(stack(TaskEditor(id = 3)), open)
    }

    @Test
    fun `a task open deeper in the stack is brought back instead of opened twice`() {
        val backStack = stack(TaskEditor(id = 3), Settings, TaskEditor())
        openEditor(backStack, TaskEditor(id = 3))
        assertEquals(stack(TaskEditor(id = 3)), backStack)
    }

    @Test
    fun `a second new reminder under another screen still opens`() {
        val backStack = stack(TaskEditor(), Trash)
        openEditor(backStack, TaskEditor())
        assertEquals(stack(TaskEditor(), Trash, TaskEditor()), backStack)
    }
}
