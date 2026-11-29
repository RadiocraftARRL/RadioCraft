import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

plugins {
    `java`
    `maven-publish`
    `idea`
    `eclipse`

    alias(libs.plugins.moddevgradle)
    // Shadow, to shade JOrbis into the mod jar under our own package (see the dependencies block).
    id("com.gradleup.shadow") version "8.3.6"
}

// Libraries copied into the mod jar with their packages relocated, instead of jar-in-jar.
val shade: Configuration by configurations.creating
configurations.implementation.get().extendsFrom(shade)

/**
 * Determines the version from Git tags following semantic versioning.
 * If the current commit is tagged and clean, uses the tag as version.
 * If dirty (uncommitted changes), appends "-dirty" to the version.
 * If not on a tagged commit, uses the latest tag with commit distance and hash.
 */
fun getVersionFromGit(): String {
    return try {
        val gitDescribe = executeCommand("git", "describe", "--tags", "--long", "--dirty", "--always")

        when {
            gitDescribe.contains("-dirty") -> {
                // Clean up the describe output and add dirty suffix
                val cleanVersion = gitDescribe.replace("-dirty", "")
                parseGitDescribe(cleanVersion) + "-dirty"
            }
            gitDescribe.matches(Regex("^v?\\d+\\.\\d+\\.\\d+$")) -> {
                // We're exactly on a tagged commit, clean state
                gitDescribe.removePrefix("v")
            }
            else -> {
                // We're not on a tagged commit or it's a complex describe output
                parseGitDescribe(gitDescribe)
            }
        }
    } catch (e: Exception) {
        logger.warn("Failed to get version from git: ${e.message}")
        "unknown"
    }
}

fun parseGitDescribe(describe: String): String {
    // Parse git describe output like "v1.0.0-5-g1234567" or "1.0.0-5-g1234567"
    val parts = describe.split("-")
    return when {
        parts.size >= 3 -> {
            val tag = parts[0].removePrefix("v")
            val distance = parts[1].toIntOrNull() ?: 0
            val hash = parts[2]
            if (distance > 0) {
                "$tag-dev.$distance+$hash"
            } else {
                tag
            }
        }
        else -> describe.removePrefix("v")
    }
}

fun executeCommand(vararg command: String): String {
    val process = ProcessBuilder(*command)
        .directory(rootDir)
        .start()

    val output = process.inputStream.bufferedReader().readText().trim()
    val exitCode = process.waitFor()

    if (exitCode != 0) {
        val error = process.errorStream.bufferedReader().readText()
        throw RuntimeException("Command failed with exit code $exitCode: $error")
    }

    return output
}

// Set version from Git
version = getVersionFromGit()

val mcVersion = libs.versions.minecraft.asProvider().get()
val mcVersionRange = libs.versions.minecraft.range.get()
val neoVersion = libs.versions.neoforge.asProvider().get()
val neoLoaderRange = libs.versions.neoforge.loader.range.get()
val neoVersionRange = libs.versions.neoforge.range.get()

base {
    archivesName = "radiocraft-neoforge-${mcVersion}"
}

// In-world GameTests live in their own source set so they never ship in the mod jar.
// They are attached to the mod for dev runs only (see doc/Testing.md).
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[gametest.compileClasspathConfigurationName].extendsFrom(configurations.compileClasspath.get())
configurations[gametest.runtimeClasspathConfigurationName].extendsFrom(configurations.runtimeClasspath.get())

neoForge {
    version = libs.versions.neoforge.asProvider().get()

    parchment {
        minecraftVersion = libs.versions.parchment.minecraft.get()
        mappingsVersion = libs.versions.parchment.asProvider().get()
    }

    mods.create("radiocraft") {
        sourceSet(project.sourceSets.getByName("main"))
        sourceSet(gametest)
    }

    // Puts Minecraft/NeoForge on the unit test classpath (plain JUnit, no game bootstrap).
    addModdingDependenciesTo(sourceSets.test.get())

    runs {
        configureEach {
            logLevel = org.slf4j.event.Level.DEBUG
        }

        create("client") {
            environment("RADIOCRAFT_DEV_ENV", "true")
            client()
            gameDirectory = file("runs/client")
        }

        create("client2") {
            environment("RADIOCRAFT_DEV_ENV", "true")
            client()
            gameDirectory = file("runs/client")
            programArguments.addAll(
                "--username","Dev2"
            )
        }

        // A dev client with the GameTests loaded, in its own folder: make a creative superflat world and
        // /test runall CableMatrixGameTests 1 false 0 16 builds every cable case to look at (doc/Testing.md).
        create("clientTests") {
            environment("RADIOCRAFT_DEV_ENV", "true")
            client()
            gameDirectory = file("runs/testworld")
            systemProperty("neoforge.enableGameTest", "true")
            systemProperty("neoforge.enabledGameTestNamespaces", "radiocraft")
            systemProperty("radiocraft.testWorld", "true")
        }

        create("server") {
            environment("RADIOCRAFT_DEV_ENV", "true")
            server()
            gameDirectory = file("runs/server")
            programArgument("--nogui")
        }

        create("data") {
            data()
            gameDirectory = file("runs/data")
            programArguments.addAll(
                "--mod", "radiocraft", "--all",
                "--output", file("src/generated/resources/").absolutePath,
                "--existing", file("src/main/resources/").absolutePath
            )
        }

        // Headless server that runs every @GameTest in the "radiocraft" namespace, then exits
        // with a non-zero code if a required test failed. Use: ./gradlew runGameTestServer
        create("gameTestServer") {
            environment("RADIOCRAFT_DEV_ENV", "true")
            type = "gameTestServer"
            gameDirectory = file("runs/gametest")
            systemProperty("neoforge.enabledGameTestNamespaces", "radiocraft")
            // Only some tests: ./gradlew runGameTestServer -Pgametests=RepeaterGameTests,SiteGameTests (GameTestFilter).
            systemProperty("radiocraft.gametests", (project.findProperty("gametests") ?: "").toString())
            logLevel = org.slf4j.event.Level.INFO
        }

    }
}

sourceSets.main.get().resources.srcDir(file("src/generated/resources"))

repositories {
    maven("https://maven.maxhenkel.de/repository/public") { name = "VoiceChat Maven" }
    maven("https://cursemaven.com") { name = "CurseMaven" }
    maven("https://repo.bluecolored.de/releases") { name = "BlueMap" } // BlueMap's API (compat/bluemap).
    maven ("https://api.modrinth.com/maven") { name = "Modrinth" } // Used by Jade
    maven ("https://maven.blamejared.com") { name = "JEI Maven" } // Dependency of TOP
    maven ("https://maven.k-4u.nl") { name = "TOP Maven" }
    // GeckoLib Cloudsmith repository (contains geckolib-neoforge artifacts)
    maven("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") { name = "GeckoLib Cloudsmith" }
    maven("https://maven.theillusivec4.top/") { name = "Curios Maven" }
    maven("https://maven.createmod.net") { name = "Create Maven" } // Create, Ponder, Flywheel
    maven("https://mvn.devos.one/snapshots") { name = "Registrate Maven" } // Registrate, which Create needs at runtime
    // Sable and Sable Companion (moving block structures: airships, boats). Only these two groups come from here.
    exclusiveContent {
        forRepository { maven("https://maven.ryanhcode.dev/releases") { name = "Sable Maven" } }
        filter {
            includeGroup("dev.ryanhcode.sable")
            includeGroup("dev.ryanhcode.sable-companion")
        }
    }
}

val jade_version = "15.10.0+neoforge"
val top_version="1.21_neo-12.0.4-6"
val jei_version="19.9.1.125" // Same JEI as TOP brings in at runtime
val geckolib_version = "4.7.5.1"
val patchouli_version = "1.21.1-92-NEOFORGE"
val curios_version = "9.5.1+1.21.1"
val create_version = "6.0.10-280"
val ponder_version = "1.0.82"
val flywheel_version = "1.0.6"
val registrate_version = "MC1.21-1.3.0+67"
val sable_companion_version = "1.6.0"
val sable_version = "2.0.6"
val veil_version = "4.3.2"
val jserialcomm_version = "2.11.4" // Released 2025-11-01.

dependencies {
    compileOnly(libs.mixinextras.common)
    compileOnly(libs.voicechat.api)
    implementation(libs.voicechat)
    implementation("mcjty.theoneprobe:theoneprobe:${top_version}")
    compileOnly("mezz.jei:jei-1.21.1-neoforge-api:${jei_version}") // JEI API from the JEI Maven (maven.blamejared.com), for client/compat
    implementation("maven.modrinth:jade:${jade_version}")
    // GeckoLib for block/entity geo models
    implementation("software.bernie.geckolib:geckolib-neoforge-${mcVersion}:${geckolib_version}")
    // Patchouli, for the guide book (assets/radiocraft/patchouli_books). Optional for players: the book only exists
    // when they install it. Runtime only, so dev runs can open the book. From maven.blamejared.com (declared above).
    runtimeOnly("vazkii.patchouli:Patchouli:${patchouli_version}")
    // Curios, for wearing the handheld (and a spare battery) on the belt. Optional: RadioCraft only talks to it when it
    // is installed (common/compat/CuriosCompat). From maven.theillusivec4.top (declared above).
    compileOnly("top.theillusivec4.curios:curios-neoforge:${curios_version}:api")
    runtimeOnly("top.theillusivec4.curios:curios-neoforge:${curios_version}")
    // Another Weather Mod (MIT, https://github.com/ITCMD/AnotherWeatherMod), localized storms for WX reports and WEFAX
    // charts. Optional for players: compat/anotherweathermod only runs when it is installed. The jar is kept in libs/
    // until the mod is on a Maven (Modrinth); it is on the runtime classpath too, so dev runs have localized weather.
    compileOnly(files("libs/anotherweathermod-neoforge-1.21.1-1.13.0.jar"))
    runtimeOnly(files("libs/anotherweathermod-neoforge-1.21.1-1.13.0.jar"))

    // JOrbis (LGPL, Maven Central), to decode the server's tape .ogg files into audio on a dedicated server, where
    // Minecraft's own Vorbis decoder (LWJGL) is not present. Shaded into the mod jar with its packages relocated
    // (tasks.shadowJar below): the Minecraft client ships its own jorbis module, and a jar-in-jar copy made the client
    // fail module resolution with "reads more than one module named jorbis" (issue #101).
    shade("org.jcraft:jorbis:0.0.17")
    // JLayer decodes MP3 internet radio streams for FM broadcast stations (2026-11-14). LGPL 2.1, from Maven Central;
    // shaded and relocated like JOrbis so it cannot clash with another mod's copy.
    shade("javazoom:jlayer:1.0.1")

    // jSerialComm (Apache 2.0 / LGPL 3, Maven Central: https://repo1.maven.org/maven2/com/fazecast/jSerialComm/), for
    // the Real-World Interface's PTT (RTS/DTR) and COS (CTS/DSR) lines (1.12 step 11). Jar-in-jar, NOT shaded: its
    // native methods are bound by JNI to the class names com.fazecast.jSerialComm.*, so relocating it would break every
    // native call (UnsatisfiedLinkError), and an unrelocated shaded copy would clash with any other mod that ships it
    // ("reads more than one module", as JOrbis did in issue #101). As a nested jar it stays intact, keeps its own
    // module name (com.fazecast.jSerialComm) and its native libraries (Windows/, Linux/, OSX/... at the jar root, which
    // it unpacks to the temp folder on first use), and NeoForge picks one copy if several mods nest it. RadioCraft only
    // touches it by reflection (common/realworld/SerialControlPort) once real_world_interface_enabled is on and an
    // interface has a serial port, so it never loads otherwise. verifyModJar checks it is nested and not unpacked.
    implementation("com.fazecast:jSerialComm:${jserialcomm_version}")
    // Not a mod, so dev runs (runClient/runServer/GameTests) only see it on MDG's legacy classpath (cross-step review).
    "additionalRuntimeClasspath"("com.fazecast:jSerialComm:${jserialcomm_version}")
    jarJar("com.fazecast:jSerialComm:[${jserialcomm_version},3.0)") {
        version { prefer(jserialcomm_version) }
    }

    // Create (https://github.com/Creators-of-Create/Create), for the alternator: compat/create only loads when Create is
    // installed and Create Crafts & Additions is not (it has its own). From maven.createmod.net (declared above).
    // Dev runs leave Create out unless asked: ./gradlew runClient -PwithCreate (or runGameTestServer -PwithCreate).
    compileOnly("com.simibubi.create:create-${mcVersion}:${create_version}:slim") { isTransitive = false }
    compileOnly("net.createmod.ponder:ponder-neoforge:${ponder_version}+mc${mcVersion}") { isTransitive = false }
    compileOnly("dev.engine-room.flywheel:flywheel-neoforge-api-${mcVersion}:${flywheel_version}")
    if(project.hasProperty("withCreate")) {
        runtimeOnly("com.simibubi.create:create-${mcVersion}:${create_version}:slim") { isTransitive = false }
        runtimeOnly("net.createmod.ponder:ponder-neoforge:${ponder_version}+mc${mcVersion}") { isTransitive = false }
        runtimeOnly("dev.engine-room.flywheel:flywheel-neoforge-${mcVersion}:${flywheel_version}")
        runtimeOnly("com.tterrag.registrate:Registrate:${registrate_version}")
    }

    // Traveler's Backpack (https://www.curseforge.com/minecraft/mc-mods/travelers-backpack, CurseForge only), for the
    // Manpack Radio Upgrade (compat/travelersbackpack, loaded only when it is installed). From CurseMaven (declared above):
    // file 9880342 is 10.1.x for NeoForge 1.21.1. Dev runs leave it out unless asked: -PwithTravelersBackpack.
    compileOnly("curse.maven:travelers-backpack-321117:9880342")
    if(project.hasProperty("withTravelersBackpack")) {
        runtimeOnly("curse.maven:travelers-backpack-321117:9880342")
    }

    // EMI, Lootr and CC: Tweaked (2026-11-29), from the Modrinth maven (declared above), compile only: compat/emi,
    // compat/lootr and compat/cctweaked are only loaded with them installed. Dev runs leave them out unless asked:
    // -PwithEmi, -PwithLootr, -PwithCcTweaked. Sound Physics Remastered needs no code (it processes the voice chat
    // audio radios play by itself): -PwithSoundPhysics only adds it to a dev run. Pinned by Modrinth version id (the
    // NeoForge 1.21.1 file): EMI 1.1.24, Lootr 1.11.38.127, CC: Tweaked 1.120.2 (1.121 needs NeoForge 21.1.265), Sound Physics Remastered 1.5.2.
    compileOnly("maven.modrinth:emi:5sIPA1To")
    compileOnly("maven.modrinth:lootr:SPOrIzX8")
    compileOnly("maven.modrinth:cc-tweaked:1ewzHZYg")
    if(project.hasProperty("withEmi"))
        runtimeOnly("maven.modrinth:emi:5sIPA1To")
    if(project.hasProperty("withLootr"))
        runtimeOnly("maven.modrinth:lootr:SPOrIzX8")
    if(project.hasProperty("withCcTweaked"))
        runtimeOnly("maven.modrinth:cc-tweaked:1ewzHZYg")
    // Sophisticated Backpacks and its Sophisticated Core (Modrinth ids of 3.26.23.2263 and 1.5.44.2506): the Manpack Radio
    // Upgrade (compat/sophisticatedbackpacks). -PwithSophisticatedBackpacks for dev runs.
    compileOnly("maven.modrinth:sophisticated-backpacks:8YikAvYD")
    compileOnly("maven.modrinth:sophisticated-core:rgBL8ySN")
    if(project.hasProperty("withSophisticatedBackpacks")) {
        runtimeOnly("maven.modrinth:sophisticated-backpacks:8YikAvYD")
        runtimeOnly("maven.modrinth:sophisticated-core:rgBL8ySN")
    }
    // BlueMap's API 2.7.2 (the one BlueMap 5.7 has), from repo.bluecolored.de (declared above), for compat/bluemap;
    // BlueMap itself (Modrinth id of 5.7-neoforge) only in dev runs that ask: -PwithBlueMap.
    compileOnly("de.bluecolored.bluemap:BlueMapAPI:2.7.2")
    if(project.hasProperty("withBlueMap"))
        runtimeOnly("maven.modrinth:bluemap:8iJcPOHJ")
    // Open Parties and Claims (Modrinth id of neoforge-1.21.1-0.33.0), for ham clubs (compat/opac): -PwithOpac for dev runs.
    compileOnly("maven.modrinth:open-parties-and-claims:yWmXD7GW")
    if(project.hasProperty("withOpac"))
        runtimeOnly("maven.modrinth:open-parties-and-claims:yWmXD7GW")
    if(project.hasProperty("withSoundPhysics"))
        runtimeOnly("maven.modrinth:sound-physics-remastered:85fA7L1W")

    // spark (https://spark.lucko.me, GPLv3), the profiler, only in dev runs that ask for it and never shipped:
    // ./gradlew runClient -Pwithspark (or runServer / runGameTestServer -Pwithspark), then /spark profiler. From the
    // Modrinth maven (declared above). 1.14 step 1.
    if(project.hasProperty("withspark")) {
        runtimeOnly("maven.modrinth:spark:1.10.124-neoforge-1.21.1")
    }

    // Sable Companion (MIT, https://github.com/ryanhcode/sable-companion), from maven.ryanhcode.dev (declared above).
    // Bundled in the mod jar: without Sable it returns every position unchanged; with Sable installed it maps blocks on a
    // moving sub-level (airship, boat) to where they really are, so radios on ships keep working (compat/sable/Sublevels).
    implementation("dev.ryanhcode.sable-companion:sable-companion-common-${mcVersion}:${sable_companion_version}")
    jarJar("dev.ryanhcode.sable-companion:sable-companion-common-${mcVersion}:[${sable_companion_version},)") {
        version { prefer(sable_companion_version) }
    }
    // Sable's API (PolyForm Shield), compile only and never bundled: mixin/MixinSableAssembly carries antenna wires onto
    // a new ship, and is skipped (@Pseudo) when Sable is not installed.
    compileOnly("dev.ryanhcode.sable:sable-common-${mcVersion}:${sable_version}") { isTransitive = false }
    // Sable itself only in dev runs that ask for it: ./gradlew runClient -PwithSable. It needs Veil
    // (maven.blamejared.com) and its Rapier physics natives.
    if(project.hasProperty("withSable")) {
        runtimeOnly("dev.ryanhcode.sable:sable-neoforge-${mcVersion}:${sable_version}") { isTransitive = false }
        runtimeOnly("dev.ryanhcode.sable:sable-sable_rapier-${mcVersion}:${sable_version}") { isTransitive = false }
        runtimeOnly("foundry.veil:veil-neoforge-${mcVersion}:${veil_version}") { isTransitive = false }
    }

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // Loading Minecraft classes initializes log4j, which writes logs/ into the working directory.
    val testRunDir = layout.buildDirectory.dir("test-run").get().asFile
    workingDir = testRunDir
    doFirst { testRunDir.mkdirs() }
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
    }
}

tasks.withType<ProcessResources>().configureEach {
    val expandProps = mapOf(
        "version" to version,
        "minecraft_version" to mcVersion,
        "neo_version_range" to neoVersionRange,
        "loader_version_range" to neoLoaderRange,
        "minecraft_version_range" to mcVersionRange
    )

    filesMatching(listOf("pack.mcmeta", "META-INF/neoforge.mods.toml", "*.mixins.json")) {
        expand(expandProps)
    }

    inputs.properties(expandProps)
    // The data generator's cache sits in src/generated/resources; it is not a resource.
    exclude(".cache/**")
}


// The shipped jar is built in two steps. Shadow relocates the shaded libraries into an intermediate jar, then modJar
// copies that jar's entries and adds the jar-in-jar mods from the jarJar task. The nested jars must not go through
// Shadow: it unpacks every .jar it is given, which left metadata.json pointing at a missing nested jar and stopped
// 1.9.1 from loading ("Failed to load mod file META-INF/jarjar/sable-companion-..."). The plain jar keeps a "slim"
// classifier so it cannot be confused with the shipped jar. verifyModJar (part of check) guards the result.
tasks.jar {
    archiveClassifier = "slim"
}

tasks.shadowJar {
    configurations = listOf(shade)
    archiveClassifier = "shaded"
    destinationDirectory = layout.buildDirectory.dir("tmp/shadowJar")
    relocate("com.jcraft", "com.arrl.radiocraft.shaded.com.jcraft")
    relocate("javazoom", "com.arrl.radiocraft.shaded.javazoom")
    exclude("META-INF/maven/**")
}

val modJar = tasks.register<Jar>("modJar") {
    description = "Builds the shipped mod jar: the shadow jar plus the jar-in-jar mods."
    group = "build"
    archiveClassifier = ""
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(zipTree(tasks.shadowJar.flatMap { it.archiveFile })) { exclude("META-INF/MANIFEST.MF") }
    from(tasks.named("jarJar"))
}

tasks.assemble {
    dependsOn(modJar)
}

// Reads the shipped jar the way the loader will, so a packaging mistake fails the build instead of a player's game.
val verifyModJar = tasks.register("verifyModJar") {
    description = "Checks the shipped jar: nested jars present and intact, shaded libraries relocated."
    group = "verification"
    // -PverifyJar=<path> checks another jar instead, such as a downloaded release.
    val jarFile = providers.gradleProperty("verifyJar").map { layout.projectDirectory.file(it) }
        .orElse(modJar.flatMap { it.archiveFile })
    inputs.file(jarFile)
    if (!project.hasProperty("verifyJar")) dependsOn(modJar)
    doLast {
        val problems = mutableListOf<String>()
        ZipFile(jarFile.get().asFile).use { zip ->
            val names = zip.entries().asSequence().map { it.name }.toSet()
            for (required in listOf("META-INF/MANIFEST.MF", "META-INF/neoforge.mods.toml", "radiocraft.mixins.json")) {
                if (required !in names) problems += "missing $required"
            }
            // Every jar listed in the jar-in-jar metadata must be in the jar as an intact jar, not unpacked into it.
            val meta = zip.getEntry("META-INF/jarjar/metadata.json")
            val listed = if (meta == null) emptyList() else {
                val json = zip.getInputStream(meta).use { groovy.json.JsonSlurper().parse(it) } as Map<*, *>
                (json["jars"] as List<*>).map { (it as Map<*, *>)["path"] as String }
            }
            for (path in listed) {
                val entry = zip.getEntry(path)
                if (entry == null) { problems += "jar-in-jar metadata lists $path, which is not in the jar"; continue }
                val nested = mutableListOf<String>()
                ZipInputStream(zip.getInputStream(entry)).use { zin ->
                    while (true) { val e = zin.nextEntry ?: break; nested += e.name }
                }
                if (nested.none { it.endsWith(".class") }) problems += "$path has no classes (not a jar?)"
                val loose = nested.filter { it.endsWith(".class") && it in names }
                if (loose.isNotEmpty()) problems += "$path is also unpacked into the jar (${loose.size} classes, e.g. ${loose.first()})"
            }
            val strayJars = names.filter { it.endsWith(".jar") && it !in listed }
            if (strayJars.isNotEmpty()) problems += "jars not listed in the jar-in-jar metadata: $strayJars"
            // Shaded libraries exist only relocated: a second copy under the original package clashes with the copy the
            // Minecraft client ships ("reads more than one module named jorbis", issue #101).
            if (names.any { it.startsWith("com/jcraft/") }) problems += "unrelocated com/jcraft classes in the jar"
            if (names.none { it.startsWith("com/arrl/radiocraft/shaded/com/jcraft/") }) problems += "relocated JOrbis missing"
            if (listed.any { it.contains("jorbis") }) problems += "JOrbis is jar-in-jar; it must be shaded (issue #101)"
            if (names.any { it.startsWith("javazoom/") }) problems += "unrelocated javazoom (JLayer) classes in the jar"
            if (names.none { it.startsWith("com/arrl/radiocraft/shaded/javazoom/") }) problems += "relocated JLayer missing"
            if (listed.any { it.contains("jlayer") }) problems += "JLayer is jar-in-jar; it must be shaded"
            // jSerialComm is the other way round: nested whole (JNI binds its class names, so it cannot be relocated).
            if (listed.none { it.contains("jSerialComm") }) problems += "jSerialComm is not jar-in-jar (the Real-World Interface's serial port)"
            if (names.any { it.startsWith("com/fazecast/") || it.contains("/com/fazecast/") }) problems += "jSerialComm classes are unpacked or relocated into the jar; it must stay a nested jar"
        }
        if (problems.isNotEmpty()) {
            throw GradleException("The mod jar ${jarFile.get().asFile.name} is broken:\n  " + problems.joinToString("\n  "))
        }
    }
}

tasks.check {
    dependsOn(verifyModJar)
}

// The mods a player must install with RadioCraft, for prodLaunchTest. Optional mods (Sable, Create, Patchouli...) are
// left out on purpose: the mod has to start without them.
val prodTestMods: Configuration by configurations.creating { isTransitive = false }
dependencies {
    prodTestMods(libs.voicechat)
    prodTestMods("software.bernie.geckolib:geckolib-neoforge-${mcVersion}:${geckolib_version}")
}

// Starts the shipped jar in a real NeoForge install (tools/prod_launch_test.py): a dedicated server and a production
// client, outside the dev environment, so a jar that will not load fails here instead of in a player's launcher.
// -PlaunchSide=server|client|both (default both; the client needs a display).
// Run by tools/push-versions.ps1 before every RadioCraft release. -Ppython=python3 picks the interpreter.
tasks.register<Exec>("prodLaunchTest") {
    description = "Launches the shipped jar on a production NeoForge server and client."
    group = "verification"
    // -PlaunchJar=<path> launches that jar instead of building one (push-versions.ps1 tests the jar it uploads).
    val jar = providers.gradleProperty("launchJar").map { layout.projectDirectory.file(it) }
        .orElse(modJar.flatMap { it.archiveFile })
    if (!project.hasProperty("launchJar")) dependsOn(verifyModJar)
    val mods = prodTestMods
    val neo = libs.versions.neoforge.asProvider().get()
    val side = providers.gradleProperty("launchSide").orElse("both")
    val python = providers.gradleProperty("python").orElse(if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3")
    inputs.file(jar)
    inputs.files(mods)
    workingDir = projectDir
    doFirst {
        commandLine(listOf(python.get(), "tools/prod_launch_test.py", "--jar", jar.get().asFile.absolutePath,
            "--neoforge", neo, "--mc", mcVersion, "--side", side.get(), "--work", "build/prod-launch") +
            mods.files.flatMap { listOf("--mod", it.absolutePath) })
    }
}

tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_RadioCraft" }
    }

    manifest {
        attributes(mapOf(
            "Specification-Title"     to "RadioCraft",
            "Specification-Vendor"    to "The American Radio Relay League",
            "Specification-Version"   to version,
            "Implementation-Title"    to "RadioCraft",
            "Implementation-Version"  to version,
            "Implementation-Vendor"   to "The RadioCraft Developers",
            "Built-On-Minecraft"      to mcVersion
        ))
    }
}

tasks.withType<JavaCompile>().configureEach {
    this.options.encoding = "UTF-8"
    this.options.getRelease().set(21)
    this.options.compilerArgs.add("-Xlint:all")
}

tasks.withType<Javadoc>().configureEach {
    this.include("**/api/**/*.java")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)

    withSourcesJar()
    withJavadocJar()
}

publishing {
    publications {
        create<MavenPublication>("radiocraft") {
            from(components["java"])
            artifactId = base.archivesName.get()
        }
    }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}

// Optional: Add a task to print the current version
tasks.register("printVersion") {
    doLast {
        println("Current version: ${version}")
    }
}