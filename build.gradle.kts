buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.3.0")              // Android Gradle Plugin
        classpath(kotlin("gradle-plugin", version = "1.9.10"))         // Kotlin plugin
        classpath("com.google.gms:google-services:4.4.0")              // Google Services (Firebase)
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}
