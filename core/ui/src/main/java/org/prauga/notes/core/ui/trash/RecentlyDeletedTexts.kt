// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.trash

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * The app's own words for its Recently deleted screen: what it keeps and what emptying it deletes.
 */
data class RecentlyDeletedTexts(
    @StringRes val explanation: Int,
    @StringRes val empty: Int,
    @StringRes val emptyAllTitle: Int,
    @PluralsRes val emptyAllMessage: Int,
    @StringRes val restored: Int,
)
