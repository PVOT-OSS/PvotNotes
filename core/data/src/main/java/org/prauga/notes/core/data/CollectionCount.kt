// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.data

data class CollectionCount(
    val id: Long,
    val name: String,
    val color: Int?,
    val count: Int,
    val icon: String? = null,
)
