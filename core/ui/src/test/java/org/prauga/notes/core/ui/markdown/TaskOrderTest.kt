// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.notes.core.ui.markdown.MarkdownBlock as B

class TaskOrderTest {
    @Test
    fun checkedTasksMoveBelowOpenTasksInTheirList() {
        val source =
            """
            - [x] first done
            - [ ] open
            - [x] last done
            """
                .trimIndent()

        assertEquals(
            listOf(
                B.Task(false, "open", 1, 0),
                B.Task(true, "first done", 0, 0),
                B.Task(true, "last done", 2, 0),
            ),
            MarkdownParser.parse(source),
        )
    }

    @Test
    fun checkedSubtasksMoveWithinTheirParent() {
        val source =
            """
            - [ ] parent
              - [x] done child
              - [ ] open child
            - [x] done parent
              - [ ] open child of done
            """
                .trimIndent()

        assertEquals(
            listOf(
                B.Task(false, "parent", 0, 0),
                B.Task(false, "open child", 2, 1),
                B.Task(true, "done child", 1, 1),
                B.Task(true, "done parent", 3, 0),
                B.Task(false, "open child of done", 4, 1),
            ),
            MarkdownParser.parse(source),
        )
    }

    @Test
    fun separateListsAndOtherBlocksKeepTheirOrder() {
        val source =
            """
            - [x] first done
            - [ ] first open

            A paragraph.

            - [x] second done
            - [ ] second open
            """
                .trimIndent()

        assertEquals(
            listOf(
                B.Task(false, "first open", 1, 0),
                B.Task(true, "first done", 0, 0),
                B.Paragraph("A paragraph."),
                B.Task(false, "second open", 6, 0),
                B.Task(true, "second done", 5, 0),
            ),
            MarkdownParser.parse(source),
        )
    }
}
