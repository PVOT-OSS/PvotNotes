// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(packageName = "org.prauga.notes", includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()

            device.findObject(By.scrollable(true))?.let { list ->
                list.fling(Direction.DOWN)
                device.waitForIdle()
                list.fling(Direction.UP)
                device.waitForIdle()
                list.findObject(By.clickable(true))?.let { note ->
                    note.click()
                    device.waitForIdle()
                    device.pressBack()
                    device.wait(Until.hasObject(By.scrollable(true)), TIMEOUT_MS)
                }
            }

            device.findObject(By.desc("More options"))?.let { menu ->
                menu.click()
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
            }
        }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
