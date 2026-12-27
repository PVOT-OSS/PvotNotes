// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.settings

import android.net.Uri

internal sealed interface SettingsEvent {
    data class Export(val folder: Uri) : SettingsEvent

    data class Import(val files: List<Uri>) : SettingsEvent
}
