package buildlogic

import groovy.namespace.QName
import groovy.util.Node

plugins {
    id("org.jetbrains.dokka-javadoc")
    id("com.vanniktech.maven.publish")
    id("buildlogic.build-version")
}

mavenPublishing {
    coordinates(
        "io.github.iamnicknack.hid4java",
        project.name,
        project.version as String
    )

    pom {
        name = "hid4java fork for FFM"
        description = "hid4java fork for FFM"
        url = "https://github.com/IAmNickNack/hid4java"
        licenses {
            license {
                name = "The MIT License (MIT)"
                url = "https://opensource.org/licenses/MIT"
            }
        }
        developers {
            developer {
                id = "iamnicknack"
                name = "I Am Nicknack"
                email = "62-opinion.leopard@icloud.com"
            }
        }
        scm {
            connection = "scm:git:git@github.com:IAmNickNack/hid4java.git"
            developerConnection = "scm:git:git@github.com:IAmNickNack/hid4java.git"
            url = "https://github.com/IAmNickNack/hid4java"
        }

        withXml {
            asNode().apply {
                val dependenciesNode = getAt(pomName("dependencies"))
                    .getAt(pomName("dependency"))
                    .filter { (it as Node).getAt(pomName("groupId")).text() == project.group.toString() }

                dependenciesNode.forEach {
                    val dependencyNode = it as Node
                    if (dependencyNode.getAt(pomName("version")).isEmpty()) {
                        dependencyNode.appendNode(pomName("version"), project.version)
                    }
                }
            }
        }
    }

    signAllPublications()
    publishToMavenCentral()
}

fun pomName(name: String) = QName("http://maven.apache.org/POM/4.0.0", name, "")
