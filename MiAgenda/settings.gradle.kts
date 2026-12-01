pluginManagement {
    // La primera sincronización permite descargar Gradle, el plugin y AAPT2.
    // Solo activar -Pmiagenda.offline=true si todas esas herramientas están en caché.
    gradle.startParameter.isOffline = providers.gradleProperty("miagenda.offline")
        .map { it.toBoolean() }.getOrElse(false)
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.android.application") {
                useModule("com.android.tools.build:gradle:${requested.version ?: "9.4.1"}")
            }
        }
    }
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "MiAgenda"
include(":app")
