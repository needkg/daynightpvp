plugins {
    java
    id("com.gradleup.shadow") version "9.0.0"
}

group = "org.callv2"

// pluginVersion (gradle.properties) is the release number. A build is a snapshot unless -Pver=vX.Y.Z asks for
// that release; CI appends its run number (or -PbuildNumber=<n>) so each uploaded jar can be told apart.
val ver = findProperty("ver") as String?
val buildNumber = (findProperty("buildNumber") as String?) ?: System.getenv("GITHUB_RUN_NUMBER")
version = when {
    ver != null && ver.startsWith("v") -> ver.drop(1)
    ver != null -> "${ver.replace('/', '-')}-SNAPSHOT"
    else -> "${property("pluginVersion")}-SNAPSHOT" + (buildNumber?.let { "-$it" } ?: "")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://jitpack.io")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:26.1.2-R0.1-SNAPSHOT")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.github.GriefPrevention:GriefPrevention:16.18.2")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.9")

    implementation("org.bstats:bstats-bukkit:3.0.2")

    testImplementation("org.spigotmc:spigot-api:26.1.2-R0.1-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // the servers ship their own drivers; the tests only need one to run the SQL
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.49.1.0")
}

tasks {
    compileJava {
        options.release = 25
        options.encoding = "UTF-8"
    }

    processResources {
        inputs.property("version", project.version)
        filesMatching("plugin.yml") { expand("version" to project.version) }
    }

    shadowJar {
        archiveClassifier = ""
        relocate("org.bstats", "org.callv2.daynightpvp.libs.bstats")
    }

    build { dependsOn(shadowJar) }
    jar { archiveClassifier = "plain" }

    test { useJUnitPlatform() }
}
