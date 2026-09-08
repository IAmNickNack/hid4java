@file:Suppress("UnstableApiUsage")
package buildlogic

fun RepositoryHandler.configureRepositories() {
    mavenLocal()
    mavenCentral()
    gradlePluginPortal()
}

settings.pluginManagement.repositories.configureRepositories()
settings.dependencyResolutionManagement.repositories.configureRepositories()
