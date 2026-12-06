plugins {
    idea
    java
    id("gg.essential.loom") version "0.10.0.+"
    id("dev.architectury.architectury-pack200") version "0.1.3"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

val baseGroup: String by project
val mcVersion: String by project
val modid: String by project
val version: String by project

group = baseGroup

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}

loom {
    launchConfigs {
        "client" {
            arg("--tweakClass", "org.spongepowered.asm.launch.MixinTweaker")
        }
    }
    runConfigs {
        remove(getByName("server"))
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
        mixinConfig("mixins.$modid.json")
    }
    mixin {
        defaultRefmapName.set("mixins.$modid.refmap.json")
    }
}

sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
}

val shadowImpl: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")

    shadowImpl("org.spongepowered:mixin:0.7.11-SNAPSHOT") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:0.8.5-SNAPSHOT")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<org.gradle.jvm.tasks.Jar> {
    archiveBaseName.set(modid)
    manifest.attributes(
        mapOf(
            "FMLCorePluginContainsFMLMod" to "true",
            "ForceLoadAsMod" to "true",
            "TweakClass" to "org.spongepowered.asm.launch.MixinTweaker",
            "MixinConfigs" to "mixins.$modid.json"
        )
    )
}

tasks.processResources {
    val props = mapOf("modid" to modid, "version" to version, "mcversion" to mcVersion, "basePackage" to baseGroup)
    inputs.properties(props)
    filesMatching(listOf("mcmod.info", "mixins.$modid.json")) {
        expand(props)
    }
}

val remapJar by tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
    archiveClassifier.set("")
    from(tasks.shadowJar)
    input.set(tasks.shadowJar.get().archiveFile)
}

tasks.jar {
    archiveClassifier.set("without-deps")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
}

tasks.shadowJar {
    archiveClassifier.set("dev")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    configurations = listOf(shadowImpl)
}

tasks.assemble.get().dependsOn(tasks.remapJar)

// Unpacks the LWJGL libraries the dev client needs from the jars Gradle already has.
val extractDevNatives by tasks.registering(Sync::class) {
    from({
        configurations.compileClasspath.get()
            .filter { it.name.endsWith("natives-windows.jar") || it.name.endsWith("natives-windows-64.jar") }
            .map { zipTree(it) }
    })
    include("**/*.dll")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    into(layout.buildDirectory.dir("natives"))
}

// Gradle 8 rejects this Loom version's runClient task, so this launches the dev client instead.
tasks.register<JavaExec>("runDev") {
    group = "loom"
    description = "Launches Minecraft with the mod loaded."
    dependsOn("classes", extractDevNatives)
    classpath = sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    mainClass.set("net.minecraft.launchwrapper.Launch")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
    workingDir = file("run")

    val loomCache = gradle.gradleUserHomeDir.resolve("caches/essential-loom")
    val versionCache = loomCache.resolve("1.8.9")
    val natives = layout.buildDirectory.dir("natives").get().asFile.absolutePath
    systemProperty("java.library.path", natives)
    systemProperty("org.lwjgl.librarypath", natives)
    systemProperty("fabric.development", "true")
    systemProperty("mixin.env.remapRefMap", "true")
    systemProperty(
        "net.minecraftforge.gradle.GradleStart.srg.srg-mcp",
        versionCache.resolve("de.oceanlabs.mcp.mcp_stable.1_8_9.22-1.8.9-forge-1.8.9-11.15.1.2318-1.8.9/mappings-srg-named.srg").absolutePath
    )
    args(
        "--accessToken", "undefined",
        "--assetsDir", loomCache.resolve("assets").absolutePath,
        "--assetIndex", "1.8.9-1.8",
        "--tweakClass", "net.minecraftforge.fml.common.launcher.FMLTweaker",
        "--tweakClass", "org.spongepowered.asm.launch.MixinTweaker",
        "--mixin", "mixins.$modid.json"
    )
    doFirst { workingDir.mkdirs() }
}
