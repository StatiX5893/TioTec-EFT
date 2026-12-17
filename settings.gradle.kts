// Indica dónde buscar herramientas y bibliotecas y qué módulos tiene TíoTec.
// Repositorios donde Gradle busca los plugins de compilación.
pluginManagement {
    repositories {
        google {
            // En Google busca los grupos de Android, Google y AndroidX.
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        // Busca plugins publicados en el portal de Gradle.
        gradlePluginPortal()
    }
}
// Ayuda a Gradle a encontrar el JDK que exige el proyecto.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// Define desde aquí los repositorios de bibliotecas de todos los módulos.
dependencyResolutionManagement {
    // Mantiene en este archivo los repositorios de bibliotecas del proyecto.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Nombre del proyecto y módulo Android que se incluye.
rootProject.name = "TioTecPreventivo"
include(":app")
