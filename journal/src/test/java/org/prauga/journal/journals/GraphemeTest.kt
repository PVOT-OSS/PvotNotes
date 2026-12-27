// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.journals

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphemeTest {
    @Test
    fun keepsOnlyTheFirstCharacter() {
        assertEquals("🧳", firstGrapheme("🧳🌴"))
        assertEquals("a", firstGrapheme("abc"))
    }

    @Test
    fun keepsJoinedEmojiWhole() {
        val family = "👨\u200D👩\u200D👧"
        assertEquals(family, firstGrapheme(family + "🎉"))
        assertEquals("🇮🇳", firstGrapheme("🇮🇳🇯🇵"))
        assertEquals("👍🏽", firstGrapheme("👍🏽!"))
        assertEquals("❤️", firstGrapheme("❤️x"))
    }

    @Test
    fun clearsBlankInput() {
        assertEquals("", firstGrapheme(""))
        assertEquals("", firstGrapheme("   "))
        assertEquals("📓", firstGrapheme(" 📓 "))
    }
}
