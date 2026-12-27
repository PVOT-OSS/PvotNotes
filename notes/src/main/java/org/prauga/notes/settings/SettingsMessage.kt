// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.settings

internal sealed interface SettingsMessage {
    data class Exported(val count: Int) : SettingsMessage

    data object ExportFailed : SettingsMessage

    data class Imported(val count: Int, val unreadable: Int) : SettingsMessage
}
