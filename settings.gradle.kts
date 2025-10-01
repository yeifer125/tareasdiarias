// Archivo: settings.gradle.kts

// Nombre del proyecto raíz
rootProject.name = "tareasdiarias"

// Incluimos el módulo principal
include(":app") // <-- cambia "app" si tu módulo se llama distinto

// Repositorios globales (para que todos los módulos los vean)
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
    }
}
