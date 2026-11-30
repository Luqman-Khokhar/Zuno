pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Zuno"
include(":app", ":core-brain", ":core-signals", ":feature-overlay", ":feature-app-ui", ":data")
