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
    dependsOn("worldJar")
    from(tasks.named("worldJar")) { into("world") }
}

tasks.jar {
    archiveFileName.set("AuthoritySMP.jar")
}

// AuthorityWorld: the Re:Zero world generator. It has to load before the worlds (STARTUP), so it's its own small
// plugin; it's packed inside AuthoritySMP.jar, whose /rezeroworld installs it (with its biomes datapack).
sourceSets {
    create("world") {
        compileClasspath += sourceSets["main"].compileClasspath
    }
}
configurations["worldCompileOnly"].extendsFrom(configurations["compileOnly"])

tasks.named<ProcessResources>("processWorldResources") {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

val worldJar = tasks.register<Jar>("worldJar") {
    archiveFileName.set("AuthorityWorld.jar")
    destinationDirectory.set(layout.buildDirectory.dir("worldjar"))
    from(sourceSets["world"].output)
}


// renders the Re:Zero world's terrain without a server (CI preview)
tasks.register<JavaExec>("worldPreview") {
    dependsOn("worldClasses")
    mainClass.set("dev.authoritysmp.world.Preview")
    classpath = sourceSets["world"].runtimeClasspath + sourceSets["world"].compileClasspath
    args = listOf(layout.buildDirectory.dir("worldpreview").get().asFile.absolutePath)
    jvmArgs = listOf("-Xmx3G", "-Djava.awt.headless=true")
}
