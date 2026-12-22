pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "billing"

include(
    ":app",
    ":core:designsystem",
    ":core:googleauth",
    ":core:sms",
    ":feature:bills",
    ":feature:cards",
    ":shared:data",
    ":shared:database",
    ":shared:di",
    ":shared:domain",
    ":shared:network",
)
