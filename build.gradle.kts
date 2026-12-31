import feather919.DownloadAssets
import feather919.GeneratePatches
import feather919.SetupSources
import java.io.ByteArrayOutputStream

plugins {
    java
}

// Versions
val feather = providers.gradleProperty("feather").get()
val tinyRemapper = providers.gradleProperty("tinyRemapper").get()
val unpick = providers.gradleProperty("unpick").get()
val vineflower = providers.gradleProperty("vineflower").get()
val lwjgl = providers.gradleProperty("lwjgl").get()

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21) // for Feather mappings & decompiling; the game itself runs on Java 8
}

repositories {
    mavenCentral()
    maven("https://libraries.minecraft.net") {
        content { excludeGroup("org.lwjgl.lwjgl") }
    }
    maven("https://repo.legacyfabric.net/legacyfabric") {
        content { includeGroup("org.lwjgl.lwjgl") }
    }
    maven("https://maven.ornithemc.net/releases") {
        content { includeGroup("net.ornithemc") }
    }
    maven("https://maven.fabricmc.net") {
        content { includeGroupAndSubgroups("net.fabricmc") }
    }
    ivy("https://piston-data.mojang.com/v1/objects") {
        content { includeGroup("com.mojang.minecraft") }
        patternLayout { artifact("[revision]/[module].[ext]") }
        metadataSources { artifact() }
    }
}

// Dependencies
val minecraft = configurations.create("minecraft")
val realms = configurations.create("realms")
val mappings = configurations.create("mappings")
val constants = configurations.create("constants")
val natives = configurations.create("natives")
val remapper = configurations.create("remapper")
val unpicker = configurations.create("unpicker")
val decompiler = configurations.create("decompiler")

configurations.configureEach { isTransitive = false }
configurations.compileOnly { extendsFrom(constants) }

dependencies {
    // Game and tools
    minecraft("com.mojang.minecraft:client:3870888a6c3d349d3771a3e9d16c9bf5e076b908@jar")
    mappings("net.ornithemc:feather-gen2:$feather:mergedv2")
    realms("com.mojang:realms:1.7.59")
    constants("net.ornithemc:feather-gen2:$feather:constants")
    remapper("net.fabricmc:tiny-remapper:$tinyRemapper:fat")
    unpicker("net.fabricmc.unpick:unpick-cli:$unpick:all")
    decompiler("org.vineflower:vineflower:$vineflower")

    // Libraries
    implementation("com.google.code.gson:gson:2.2.4")
    implementation("com.google.guava:guava:17.0")
    implementation("com.ibm.icu:icu4j-core-mojang:51.2")
    implementation("com.mojang:authlib:1.5.21")
    implementation("com.mojang:netty:1.8.8")
    implementation("com.paulscode:codecjorbis:20101023")
    implementation("com.paulscode:codecwav:20101023")
    implementation("com.paulscode:libraryjavasound:20101123")
    implementation("com.paulscode:librarylwjglopenal:20100824")
    implementation("com.paulscode:soundsystem:20120107")
    implementation("commons-codec:commons-codec:1.9")
    implementation("commons-io:commons-io:2.4")
    implementation("commons-logging:commons-logging:1.1.3")
    implementation("io.netty:netty-all:4.0.23.Final")
    implementation("net.java.dev.jna:jna:3.4.0")
    implementation("net.java.dev.jna:platform:3.4.0")
    implementation("net.java.jinput:jinput:2.0.5")
    implementation("net.java.jutils:jutils:1.0.0")
    implementation("net.sf.jopt-simple:jopt-simple:4.6")
    implementation("org.apache.commons:commons-compress:1.8.1")
    implementation("org.apache.commons:commons-lang3:3.3.2")
    implementation("org.apache.httpcomponents:httpclient:4.3.3")
    implementation("org.apache.httpcomponents:httpcore:4.3.2")
    implementation("org.apache.logging.log4j:log4j-api:2.0-beta9")
    implementation("org.apache.logging.log4j:log4j-core:2.0-beta9")
    implementation("org.lwjgl.lwjgl:lwjgl:$lwjgl")
    implementation("org.lwjgl.lwjgl:lwjgl_util:$lwjgl")
    implementation("oshi-project:oshi-core:1.1")
    implementation("tv.twitch:twitch:6.5")

    // Natives
    val os = System.getProperty("os.name").lowercase()
    val platform = if ("mac" in os) "osx" else if ("windows" in os) "windows" else "linux"
    natives("org.lwjgl.lwjgl:lwjgl-platform:$lwjgl:natives-$platform")
}

// Decompiling
val realmsJar = layout.buildDirectory.file("minecraft/realms.jar")
val libraries = configurations.compileClasspath
val mappingsFile = layout.buildDirectory.file("mappings/mappings.tiny")
val definitionsFile = layout.buildDirectory.file("mappings/definitions.unpick")
val namedJar = layout.buildDirectory.file("minecraft/named.jar")
val unpickedJar = layout.buildDirectory.file("minecraft/unpicked.jar")
val decompiledCode = layout.buildDirectory.dir("decompiled")

fun JavaExec.arguments(list: () -> List<Any>) = argumentProviders.add { list().map(Any::toString) }

val extractMappings = tasks.register<Sync>("extractMappings") {
    from({ zipTree(mappings.singleFile) }) {
        include("mappings/mappings.tiny", "extras/definitions.unpick")
        eachFile { path = name }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("mappings"))
}

val remap = tasks.register<JavaExec>("remap") {
    inputs.files(minecraft, extractMappings, libraries)
    outputs.file(namedJar)
    classpath = remapper
    mainClass = "net.fabricmc.tinyremapper.Main"
    arguments {
        listOf(minecraft.singleFile, namedJar.get(), mappingsFile.get(), "official", "named") + libraries.get().files +
            listOf("--renameInvalidLocals", "--rebuildSourceFilenames", "--fixPackageAccess")
    }
    doFirst { delete(namedJar) }
}

val remapRealms = tasks.register<JavaExec>("remapRealms") {
    inputs.files(realms, minecraft, extractMappings)
    outputs.file(realmsJar)
    classpath = remapper
    mainClass = "net.fabricmc.tinyremapper.Main"
    arguments { listOf(realms.singleFile, realmsJar.get(), mappingsFile.get(), "official", "named", minecraft.singleFile) }
    doFirst { delete(realmsJar) }
}
dependencies.implementation(files(remapRealms))

val nameConstants = tasks.register<JavaExec>("nameConstants") {
    inputs.files(remap, extractMappings, constants, libraries)
    outputs.file(unpickedJar)
    classpath = unpicker
    mainClass = "daomephsta.unpick.cli.Main"
    arguments { listOf(namedJar.get(), unpickedJar.get(), definitionsFile.get(), constants.singleFile) + libraries.get().files }
    errorOutput = ByteArrayOutputStream()
    doFirst { delete(unpickedJar) }
}

val decompile = tasks.register<JavaExec>("decompile") {
    inputs.files(nameConstants, libraries)
    outputs.dir(decompiledCode)
    classpath = decompiler
    mainClass = "org.jetbrains.java.decompiler.main.decompiler.ConsoleDecompiler"
    maxHeapSize = "4g"
    arguments {
        listOf("--log-level=error", "--indent-string=    ", "--only=net/minecraft") + libraries.get().files.map { "-e=$it" } +
            listOf(unpickedJar.get(), decompiledCode.get())
    }
    doFirst { delete(decompiledCode) }
}

// Patches
tasks.register<SetupSources>("setup") {
    group = "minecraft"
    description = "Decompiles Minecraft into src/main/java and applies the patches"
    dependsOn(decompile)
    decompiled = decompiledCode
    patches = layout.projectDirectory.dir("patches")
    sources = layout.projectDirectory.dir("src/main/java")
}

tasks.register<GeneratePatches>("genPatches") {
    group = "minecraft"
    description = "Saves your changes in src/main/java to patches/"
    dependsOn(decompile)
    decompiled = decompiledCode
    patches = layout.projectDirectory.dir("patches")
    sources = layout.projectDirectory.dir("src/main/java")
}

// Running
val extractResources = tasks.register<Sync>("extractResources") {
    from({ zipTree(minecraft.singleFile) }) { exclude("**/*.class", "META-INF/**", "log4j2.xml") }
    into(layout.buildDirectory.dir("resources/minecraft"))
}

val extractNatives = tasks.register<Sync>("extractNatives") {
    from({ zipTree(natives.singleFile) }) { exclude("META-INF/**") }
    into(layout.buildDirectory.dir("natives"))
}

val downloadAssets = tasks.register<DownloadAssets>("downloadAssets") {
    indexUrl = "https://launchermeta.mojang.com/v1/packages/f6ad102bcaa53b1a58358f16e376d548d44933ec/1.8.json"
    assets = layout.projectDirectory.dir(".gradle/assets")
}

tasks.compileJava {
    options.encoding = "UTF-8"
    options.release = 8
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "1000", "-nowarn", "-Xlint:-options"))
}

tasks.register<JavaExec>("runClient") {
    group = "minecraft"
    description = "Starts the game. Pick a name with -Pusername=Name"
    val run = layout.projectDirectory.dir("run").asFile
    inputs.files(extractNatives)
    classpath = sourceSets.main.get().output + files(extractResources) + sourceSets.main.get().runtimeClasspath
    mainClass = "net.minecraft.client.main.Main"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(8)
        vendor = JvmVendorSpec.AZUL // other Java 8 builds run poorly on Apple Silicon
    }
    workingDir = run
    maxHeapSize = "2g"
    systemProperty("java.library.path", layout.buildDirectory.dir("natives").get().asFile.path)
    args(
        "--username", providers.gradleProperty("username").getOrElse("Player"),
        "--version", "1.8.9",
        "--accessToken", "0",
        "--userProperties", "{}",
        "--gameDir", run.path,
        "--assetsDir", downloadAssets.get().assets.get().asFile.path,
        "--assetIndex", "1.8",
    )
    dependsOn(downloadAssets)
    doFirst { run.mkdirs() }
}
