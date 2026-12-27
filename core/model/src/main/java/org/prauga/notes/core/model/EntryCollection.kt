// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.model

/** [icon] is one emoji (a single grapheme), or null for none. */
data class EntryCollection(
    val id: Long = 0,
    val name: String,
    val color: Int? = null,
    val icon: String? = null,
)
