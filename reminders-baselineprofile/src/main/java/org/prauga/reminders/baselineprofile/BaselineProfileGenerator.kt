// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(packageName = "org.prauga.reminders", includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()

            device.findObject(By.scrollable(true))?.let { list ->
                list.fling(Direction.DOWN)
                device.waitForIdle()
                list.fling(Direction.UP)
                device.waitForIdle()
            }

            val newReminder =
                device.findObject(By.desc("New reminder"))
                    ?: device.findObject(By.text("New reminder"))
            newReminder?.let { fab ->
                fab.click()
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
            }
        }
}
