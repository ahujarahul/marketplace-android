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
    }
}

rootProject.name = "RogersMarketplace"

include(":app")

// Core modules
include(":core:domain")
include(":core:data")
include(":core:presentation")
include(":core:design-system")

// Feature modules
include(":feature:listings:domain")
include(":feature:listings:data")
include(":feature:listings:presentation")

include(":feature:createlisting:domain")
include(":feature:createlisting:data")
include(":feature:createlisting:presentation")
