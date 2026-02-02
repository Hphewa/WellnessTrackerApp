// settings.gradle.kts
pluginManagement {
    repositories {
        // ok to keep these filters for plugins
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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // 👉 add JitPack for MPAndroidChart
        maven(url = "https://jitpack.io")
    }
}

rootProject.name = "LabExam03_wellnessTracker"
include(":app")
