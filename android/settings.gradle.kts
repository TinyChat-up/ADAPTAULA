pluginManagement {
    repositories {
        google { content { includeGroupByRegex("(com\\.android|com\\.google|androidx).*") } }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google { content { includeGroupByRegex("(com\\.android|com\\.google|androidx).*") } }
        mavenCentral()
    }
}

rootProject.name = "AdaptAula"
include(":nucleo", ":app")
