// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://pvot-oss.github.io/PvotCloud/maven") {
            content { includeGroup("org.prauga.cloud") }
        }
        maven("https://pvot-oss.github.io/Veya-sdk/maven") {
            content { includeGroup("org.prauga.assistant") }
        }
    }
}

rootProject.name = "Notes"

include(":notes")

include(":reminders")

include(":journal")

include(":notes-baselineprofile")

include(":journal-baselineprofile")

include(":reminders-baselineprofile")

include(":core:model")

include(":core:ical")

include(":core:data")

include(":core:ui")

includeBuild("PvotLib")
