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
    // the Nexus base plugin (only touched when it is installed)
    compileOnly(project(":nexus"))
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


// checks a plugin jar (modules/*.jar) against this Paper API: prints APICHECK| lines in the CI log
tasks.register("apiCheck") {
    doLast {
        val cp = configurations.getByName("compileClasspath").resolve().joinToString(File.pathSeparator) { it.absolutePath }
        val jar = (project.findProperty("checkJar") ?: "modules/CastSMP.jar").toString()
        val proc = ProcessBuilder("java", "tools/ApiCheck.java", jar, cp).redirectErrorStream(true).start()
        proc.inputStream.bufferedReader().forEachLine { println(it) }
        proc.waitFor()
    }
}
