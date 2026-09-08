pluginManagement {
    apply(from = "build-logic/src/main/kotlin/buildlogic/repositories.settings.gradle.kts")
}
includeBuild("build-logic")

rootProject.name = "hid4java"
