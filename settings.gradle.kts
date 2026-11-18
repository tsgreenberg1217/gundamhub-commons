pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "gundamhub-commons-build"

// Project names double as artifact ids, so services that `includeBuild("../gundamhub-commons")`
// get com.gundamhub:gundamhub-platform and com.gundamhub:gundamhub-commons substituted automatically.
include("gundamhub-platform", "gundamhub-commons")
