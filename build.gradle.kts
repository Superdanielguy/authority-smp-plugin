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
    // the server itself (for the world generator), unpacked by CI into paper-server/
    val paperServer = file("paper-server")
    if (paperServer.exists()) compileOnly(fileTree(paperServer) { include("versions/**/*.jar", "libraries/**/*.jar") })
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


