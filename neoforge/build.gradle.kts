import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput

// neoforge: full NeoForge userdev via ModDevGradle. Shares the common module's
// source directly (single copy -> no drift).
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x
// branch (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to
// the version it prints — mavenLocal() below resolves it.

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
// Groovy-truth lookup: a missing or empty property is null.
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }
fun rootFindProp(name: String): String? = rootProject.findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :neoforge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
// A cell neroeconomy has no build for compiles against a neighbouring line (neroeconomy_mc_* in gradle.properties).
val neroeconomyMc = (findProperty("neroeconomy_mc_neoforge_$mc") ?: findProperty("neroeconomy_mc_$mc") ?: mc).toString()
// Upper bound of this cell's Minecraft range: the next minor line (26.1.2 -> 26.2, 26.2 -> 26.3), same
// expression as Neroland Core. Without it a jar built for one line loads on the next and fails on a changed
// signature at runtime instead of a clean loader message.
val mcCeiling = prop("mc_ceiling_$mc") ?: mc.split('.').filter { it.isNotEmpty() }.let { "${it[0]}.${it[1].toInt() + 1}" }
// Lowest Minecraft this jar accepts: the compiled version, or an older hotfix sibling (gradle.properties).
// 1.21.x cells spell out their [floor, ceiling) range there (mc_floor_<v> / mc_ceiling_<v>).
val mcFloor = prop("mc_floor_$mc") ?: mc
val neoVersion = prop("neo_version_$mc")
val jeiVersion = prop("jei_version_$mc")
val emiFile = prop("emi_file_neoforge_$mc")
val nerolandcoreVersion = rootProp("nerolandcore_version")

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (neoforge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the fabric cell of the same version).
base { archivesName = "neroarcade-neoforge-$mc" }

// Publish this cell's jar as a Maven artifact so other Nero mods can declare NeroArcade a dependency:
// `za.co.neroland.neroarcade:neroarcade-neoforge-<mc>:<version>`. Mirrors Neroland Core's publishing setup.
// `./gradlew publishToMavenLocal` installs all nine cells locally for dev. Dependency-free POM on purpose.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "neroarcade-neoforge-$mc"
            version = rootProp("mod_version")
            artifact(tasks.named("jar"))
        }
    }
    // Remote target so a fresh CI runner / clone (empty ~/.m2) can resolve NeroArcade — GitHub Packages
    // Maven for the NeroArcade repo. `publishToMavenLocal` still works for local dev; `publish` (or
    // publishModPublicationToGitHubPackagesRepository) pushes here. Auth: gradle props gpr.user/gpr.key,
    // else env GITHUB_ACTOR/GITHUB_TOKEN (both present in GitHub Actions). Lazy getOrNull() means a
    // build that doesn't touch this repo (e.g. a contributor with no token) won't fail at configuration.
    // Privacy (POPIA/GDPR): publishes only build artifacts + version strings, no personal data.
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Neroland/neroarcade")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
        }
    }
}

repositories {
    mavenLocal() // resolves a self-built NeoForge 26.2 until the official jar drops
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

// --- NeroEconomy (optional coin-op bridge) --------------------------------------------------------------------
// compileOnly behind compat/economy: one bridge class imports it, found through META-INF/services after isModLoaded.
// `neroeconomy_compat=false` (gradle.properties or -P) drops the dependency, excludes the bridge class and its services
// line, and leaves the optional manifest entry out, so the mod builds with no NeroEconomy artifact at all.
// Per-MC override neroeconomy_compat_<mc> wins (NeroEconomy has no 1.21.x builds yet, see gradle.properties).
val economyOn = (rootFindProp("neroeconomy_compat_$mc") ?: rootFindProp("neroeconomy_compat") ?: "true").trim() == "true"
val economyVersion = rootProp("neroeconomy_version")
if (!economyOn) {
    sourceSets.main.get().java.exclude("za/co/neroland/neroarcade/compat/economy/bridge/NeroEconomyCoinOp.java")
    sourceSets.main.get().resources.exclude("META-INF/services/za.co.neroland.neroarcade.compat.economy.CoinOpSeam")
}

// Plain-JVM unit tests (JUnit 5, no game bootstrap). The shared tests live in
// common/src/test/java but, since `common` is not a Gradle node, they are WIRED here, in the
// neoforge nodes only: ModDevGradle exposes the modding classpath to extra source sets via
// addModdingDependenciesTo (below), which Loom/ForgeGradle have no equivalent for. Run with
// `gradlew :neoforge:<mc>:test`; `build`/`check` runs them automatically, so every neoforge cell
// build runs the suite. (Same pattern as Neroland Core.)
sourceSets.test.get().java.srcDir("${rootProject.projectDir}/common/src/test/java")
sourceSets.test.get().resources.srcDir("${rootProject.projectDir}/common/src/test/resources")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

dependencies {
    // Neroland Core — REQUIRED shared foundation (config schema). Core ships as its own mod and
    // loads BEFORE NeroArcade (see neoforge.mods.toml, ordering = AFTER); it is never bundled.
    implementation("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")

    // NeroEconomy - OPTIONAL (see the compat block above). compileOnly: never bundled, never a hard requirement.
    if (economyOn) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:$economyVersion")
        // Dev clients load NeroEconomy only with -PwithNeroEconomy; the default run proves it stays optional.
        if (project.hasProperty("withNeroEconomy")) {
            runtimeOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:$economyVersion")
        }
    }

    // Sentry SDK embedded via NeoForge JarJar so players need no extra download (JarJar dedupes if
    // another mod also ships Sentry). Adds it to the compile classpath AND the mod jar.
    "jarJar"(implementation("io.sentry:sentry:8.64.0")!!)

    // JEI (optional recipe-viewer compat; the compat/jei plugin loads only when JEI is present). The API
    // is compile-time; the full NeoForge artifact is runtime-only (dev/test) so it is never published as a
    // hard dependency. Per-MC-version via jei_version_<mc> (BlameJared maven, inherited from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-neoforge-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-neoforge:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat). EMI ships one jar per loader with its API inside, so compile
    // against the whole jar; it is never published as a dependency. The dev client loads it only with
    // -PwithEmi, so default runs keep the plain JEI setup.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }
}

// Expand neoforge.mods.toml from src/main/templates into a generated resources dir
// (same pattern as the repo-root build). The template is NOT under src/main/resources,
// so the IDE never copies a RAW (token-laden) mods.toml into bin/main;
// neoForge.ideSyncTask runs this on IDE sync so bin/main gets the EXPANDED manifest
// and Run & Debug works — values stay dynamic (from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "minecraft_version_range" to "[$mcFloor,$mcCeiling)",
        // Floor at the compiled Core version: a too-old Core would be missing APIs NeroArcade
        // links against, which surfaces as a NoSuchMethodError deep in gameplay instead of a clean
        // "update Neroland Core" loader message.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
        // The optional NeroEconomy entry (floor = the compiled version), or "" when neroeconomy_compat=false.
        "neroeconomy_dep" to (if (economyOn) "\n# NeroEconomy - OPTIONAL: coin-op play and paid downloads when present (economy.coinOp, off by default).\n[[dependencies.${rootProp("mod_id")}]]\nmodId = \"neroeconomy\"\ntype = \"optional\"\nversionRange = \"[$economyVersion,)\"\nordering = \"AFTER\"\nside = \"BOTH\"\n" else ""),
    )
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    if (stonecutter.eval(mc, "<1.20.5")) {
        filesMatching("META-INF/neoforge.mods.toml") {
            name = "mods.toml"
            filter { line: String -> line.replace("type = \"required\"", "mandatory = true")
                                 .replace("type = \"optional\"", "mandatory = false") }
            // NeoForge before 20.4 has no [[mixins]] table: the config is declared in the jar manifest instead.
            if (stonecutter.eval(mc, "<1.20.4")) {
                filter { line: String -> if (line == "[[mixins]]" || line == "config = \"neroarcade-common.mixins.json\"") "" else line }
            }
        }
    }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)

if (stonecutter.eval(mc, "<1.20.4")) {
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "neroarcade-common.mixins.json"))
    }
}

// Bundle the public wiki/*.md pages (plus a generated index.json) under assets/neroarcade/wiki so the
// NeroLink module's wiki section can serve them (WIKI CONTRACT v1).
val generateWikiResources = tasks.register<Copy>("generateWikiResources") {
    val wikiSrcDir = file("${rootProject.projectDir}/wiki")
    from(wikiSrcDir) {
        include("*.md")
        into("assets/neroarcade/wiki")
    }
    into(layout.buildDirectory.dir("generated/sources/wiki"))
    doLast {
        val outDir = layout.buildDirectory.dir("generated/sources/wiki/assets/neroarcade/wiki").get().asFile
        outDir.mkdirs()
        val entries = mutableListOf<Pair<String, String>>()
        wikiSrcDir.listFiles()?.filter { it.isFile && it.name.endsWith(".md") }?.sortedBy { it.name }?.forEach { f ->
            val slug = f.name.substring(0, f.name.length - 3)
            var title = slug.replace('-', ' ')
            for (line in f.readLines(Charsets.UTF_8)) {
                val t = line.trim()
                if (t.startsWith("# ")) { title = t.substring(2).trim(); break }
                if (t.isNotEmpty()) break
            }
            entries += slug to title
        }
        val sb = StringBuilder("{\n  \"pages\": [\n")
        entries.forEachIndexed { i, e ->
            sb.append("    {\"slug\": ").append(JsonOutput.toJson(e.first))
              .append(", \"title\": ").append(JsonOutput.toJson(e.second)).append("}")
              .append(if (i < entries.size - 1) "," else "").append("\n")
        }
        sb.append("  ]\n}\n")
        File(outDir, "index.json").writeText(sb.toString(), Charsets.UTF_8)
    }
}
sourceSets.main.get().resources.srcDir(generateWikiResources)

// These NeoForge POMs (20.2, 20.3, 20.5) predate the ModDevGradle variants. The original userdev jar supplies
// the game patches and the original POM supplies dependencies for the compile and test classpaths.
if (mc in listOf("1.20.2", "1.20.3", "1.20.5")) {
    dependencies.components.withModule("net.neoforged:neoforge") {
        val details = this
        if (details.id.version == neoVersion) {
            details.withVariant("sources") {
                withDependencies { clear() }
            }
            details.addVariant("legacyModDevBundle") {
                withCapabilities { addCapability("net.neoforged", "neoforge-moddev-bundle", neoVersion!!) }
                withFiles { addFile("neoforge-$neoVersion-userdev.jar") }
            }
            listOf("compile", "runtime").forEach { pomVariant ->
                details.addVariant("legacyModDev-$pomVariant", pomVariant) {
                    withCapabilities {
                        removeCapability("net.neoforged", "neoforge")
                        addCapability("net.neoforged", "neoforge-dependencies", neoVersion!!)
                    }
                    withFiles { removeAllFiles() }
                }
            }
        }
    }
}

neoForge {
    // setVersion (NOT `version =`, which would set the Gradle project's version in Kotlin).
    setVersion(neoVersion)
    ideSyncTask(generateModMetadata)

    // Give the unit-test source set the same (de-obfuscated) Minecraft + NeoForge classpath as
    // main, so tests can use game types (Identifier, ...) without a running server.
    addModdingDependenciesTo(sourceSets.test.get())

    val at = rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg")
    if (at.exists()) {
        accessTransformers.from(at.absolutePath)
    }

    runs {
        register("client") {
            client()
            gameDirectory.set(file("runs/client"))
        }
        register("server") {
            server()
            gameDirectory.set(file("runs/server"))
        }

        // Stop ModDevGradle from (re)generating absolute, machine-specific
        // "neoforge - Client/Server" entries into multiloader/.vscode/launch.json
        // on every Gradle/IDE sync. The committed relative configs
        // (${workspaceFolder} + preLaunchTask) are the source of truth.
        // Mirrors the root build's runs.configureEach { disableIdeRun() }.
        configureEach {
            disableIdeRun()
            // ModDevGradle run tasks IGNORE Gradle's `--debug-jvm` (unlike Fabric Loom), so VS Code
            // can't attach. Opt-in JDWP agent instead: the 'ML: Debug NeoForge ...' tasks pass
            // `-PneroarcadeDebug`, which makes the game JVM suspend listening on :5005 so the matching
            // 'Debug: NeoForge ...' attach config can connect. No effect on normal runs/builds.
            if (project.hasProperty("neroarcadeDebug")) {
                jvmArguments.add("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
            }
        }
    }

    mods {
        register(rootProp("mod_id")) {
            sourceSet(sourceSets.main.get())
        }
    }
}

// ecjCheck: run the Eclipse compiler (the SAME analyzer VS Code's Java extension uses) over the shared
// common + neoforge main sources, with the repo-root tools/ecj.prefs mirroring the IDE's diagnostic
// settings. Surfaces Problems-panel diagnostics (null analysis, unused members, unnecessary
// suppressions, ...) from the command line / gradle MCP. Warnings are reported in the log; the task only
// FAILS on real errors. The NeoForge module is analysed because its compile classpath resolves the full
// vanilla + NeoForge API (common alone is raw vanilla and won't resolve loader-facing references), and
// its main sourceSet already includes the common sources (srcDir above). Mirrors the repo-root ecjCheck.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:+")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + neoforge main sources and report its diagnostics."
    notCompatibleWithConfigurationCache("assembles the analysis classpath at execution time")
    dependsOn(tasks.named("compileJava"))
    classpath = ecj
    mainClass = "org.eclipse.jdt.internal.compiler.batch.Main"
    val exec = this
    doFirst {
        val main = sourceSets.main.get()
        val analysisCp = (main.compileClasspath.files + main.output.files)
                .filter { it.exists() }
                .joinToString(File.pathSeparator)
        // The source FILES, not the source dirs, so any source excludes apply here exactly as in
        // compileJava. Passed through an @argfile (forward slashes) to keep the Windows command line short.
        val ecjSources = project.layout.buildDirectory.file("tmp/ecjCheck/sources.txt").get().asFile
        ecjSources.parentFile.mkdirs()
        ecjSources.writeText(main.java.files.joinToString("\n") { it.absolutePath.replace('\\', '/') } + "\n")
        val srcDirs = listOf("@" + ecjSources.absolutePath.replace('\\', '/'))
        exec.args = listOf(
                "--release", "${project.extra["javaRelease"]}",
                "-proc:none",
                "-d", "none",
                "-properties", rootProject.file("tools/ecj.prefs").absolutePath,
                // No '-warn:' override — tools/ecj.prefs is the single source of truth for severities.
                // A CLI -warn:+token forces a category ON regardless of the prefs `ignore`, so the
                // framework-interop nullness categories would re-appear. nullanalysis=enabled in the
                // prefs already turns annotation-based analysis on for the genuine categories.
                "-annotationpath", "CLASSPATH",
                "-classpath", analysisCp,
        ) + srcDirs
    }
}
