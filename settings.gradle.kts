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
    ":core:autosend",
    ":core:designsystem",
    ":core:googleauth",
    ":core:reminders",
    ":core:sms",
    ":feature:bills",
    ":feature:cards",
    ":feature:dashboard",
    ":feature:guide",
    ":feature:installments",
    ":shared:data",
    ":shared:database",
    ":shared:di",
    ":shared:domain",
    ":shared:network",
)
