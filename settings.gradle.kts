pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GarudKavach"

include(":app")

include(":core:common")
include(":core:network")
include(":core:auth")
include(":core:database")
include(":core:designsystem")
include(":core:notifications")

include(":feature:auth")
include(":feature:superadmin")
include(":feature:manager")
include(":feature:hr")
include(":feature:finance")
include(":feature:customer")
include(":feature:guard")

include(":shared:chat")
include(":shared:tracking")
include(":shared:queries")
include(":shared:guards")
include(":shared:finance")
include(":shared:audit")
include(":shared:overview")
