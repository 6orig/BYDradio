pluginManagement {
    repositories {
        google()
        // Google's Maven Central mirror first: avoids repo.maven.apache.org
        // 429 rate-limiting on shared GitHub runner IPs.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}
rootProject.name = "XiaoAI"
include(":app")
