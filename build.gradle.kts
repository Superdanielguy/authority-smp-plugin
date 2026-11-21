plugins {
    java
}

group = "dev.authoritysmp"
// 1.0.N, where N is the GitHub Actions build it came from (the auto-updater compares these)
version = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // keep the "build" part so this never jumps to a different Minecraft version by accident
    compileOnly("io.papermc.paper:paper-api:26.2.build.+")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveFileName.set("AuthoritySMP.jar")
}

// AuthorityDeep: the tiny world-generator plugin for the deep caves. It has to load before the worlds (STARTUP), so it's
// its own plugin; it's packed inside AuthoritySMP.jar, which installs it into plugins/ and keeps it up to date.
sourceSets {
    create("deep") {
        compileClasspath += sourceSets["main"].compileClasspath
    }
}
configurations["deepCompileOnly"].extendsFrom(configurations["compileOnly"])

tasks.named<ProcessResources>("processDeepResources") {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

val deepJar = tasks.register<Jar>("deepJar") {
    archiveFileName.set("AuthorityDeep.jar")
    destinationDirectory.set(layout.buildDirectory.dir("deep"))
    from(sourceSets["deep"].output)
}

tasks.processResources {
    dependsOn(deepJar)
    from(deepJar) { into("deep") }
}
