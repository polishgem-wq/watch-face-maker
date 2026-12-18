pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            // Needed by Google's watch face validator (validator-push-android).
            content { includeGroup("com.github.xgouchet") }
        }
    }
}
rootProject.name = "watch-face-maker"
include(":app", ":wear")
