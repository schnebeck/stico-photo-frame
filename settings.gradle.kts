// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// The library shared by the frame and its companion: the submodule, or the folder named by this property
val coreFolder = file(providers.gradleProperty("photoframe.core").getOrElse("core"))
require(coreFolder.resolve("build.gradle.kts").isFile) {
    "The library is missing in $coreFolder. Fetch it with: git submodule update --init"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files(coreFolder.resolve("gradle/libs.versions.toml")))
        }
    }
}

rootProject.name = "PhotoFrame"
include(":core")
project(":core").projectDir = coreFolder
include(":app")
