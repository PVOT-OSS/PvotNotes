// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.collections

internal sealed interface CollectionsMessage {
    data class Exported(val count: Int) : CollectionsMessage

    data class Imported(val count: Int) : CollectionsMessage

    data object ExportFailed : CollectionsMessage
}
