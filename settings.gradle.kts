pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven {
            url = uri("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
        }
        maven {
            url = uri("https://cache-redirector.jetbrains.com/plugins.gradle.org/m2")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven {
            url = uri("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
        }
        mavenCentral()
    }
}

rootProject.name = "MyanAlertAndroid"

include(":app")
include(":core:designsystem")
include(":core:model")
