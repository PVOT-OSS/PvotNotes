// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.feed

import java.time.LocalDate

/** A quick entry just saved; [day] is set when it went to a day other than today. */
internal data class QuickEntry(val id: Long, val day: LocalDate?)
