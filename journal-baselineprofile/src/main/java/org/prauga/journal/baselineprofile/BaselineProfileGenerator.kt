// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.baselineprofile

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
        rule.collect(packageName = "org.prauga.journal", includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()

            device.findObject(By.scrollable(true))?.let { home ->
                home.fling(Direction.DOWN)
                device.waitForIdle()
                home.fling(Direction.UP)
                device.waitForIdle()
            }

            val allEntries =
                device.findObject(By.text("All entries"))
                    ?: device.findObject(By.desc("All entries"))
            allEntries?.let { entry ->
                entry.click()
                device.wait(Until.hasObject(By.scrollable(true)), TIMEOUT_MS)
                device.findObject(By.scrollable(true))?.let { feed ->
                    feed.fling(Direction.DOWN)
                    device.waitForIdle()
                    feed.fling(Direction.UP)
                    device.waitForIdle()
                }
                device.pressBack()
                device.waitForIdle()
            }
        }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
