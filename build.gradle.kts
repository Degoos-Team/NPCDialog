plugins {
    kotlin("jvm") version "2.1.21"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.hytale"
version = "1.3.3"

val hytaleInstallationPath = providers.gradleProperty("hytale.path").get()
val hytaleServerExecutablePath = "$hytaleInstallationPath/Server/HytaleServer.jar"

kotlin {
    jvmToolchain(25)
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(files(hytaleServerExecutablePath))
    implementation(kotlin("stdlib"))
}

tasks.shadowJar {
    archiveBaseName = "NPCDialog"
    archiveVersion = "1.3.3"
    archiveClassifier = ""
}
