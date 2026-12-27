// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

plugins {
    alias(libs.plugins.pvot.android.application)
    alias(libs.plugins.pvot.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "org.prauga.reminders"

    defaultConfig {
        applicationId = "org.prauga.reminders"
        versionCode = rootProject.extra["reminders.versionCode"] as Int
        versionName = rootProject.extra["reminders.versionName"] as String
    }

    buildTypes {
        debug { applicationIdSuffix = ".dev" }
        release { optimization { enable = true } }
    }
}

// The baseline profile is collected on nonMinifiedRelease, which still runs R8 under AGP 9: its
// names
// must stay real for the profile to apply to the release build.
androidComponents {
    onVariants(selector().withBuildType("nonMinifiedRelease")) {
        it.proguardFiles.add(layout.projectDirectory.file("baseline-profile-rules.pro"))
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(
        rootProject.layout.projectDirectory.file("compose-stability.conf")
    )
}

dependencies {
    baselineProfile(project(":reminders-baselineprofile"))
    implementation(libs.androidx.profileinstaller)
    implementation(libs.pvot.cloud.sdk.agent)
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(libs.pvot.design.system)
    implementation(libs.pvot.app.lock)
    implementation(libs.pvot.core.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.timber)
    implementation(libs.androidx.lifecycle.runtime.ktx)
}
