import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, JEI/EMI, unit tests, neoforge.mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.neoforge; this file holds what NeroArcade does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val mc = node.mc
fun rootProp(name: String): String = rootProject.property(name).toString()
fun rootFindProp(name: String): String? = rootProject.findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// --- NeroEconomy (optional coin-op bridge) --------------------------------------------------------------------
// compileOnly behind compat/economy: one bridge class imports it, found through META-INF/services after isModLoaded.
// `neroeconomy_compat=false` (gradle.properties or -P) drops the dependency, excludes the bridge class and its services
// line, and leaves the optional manifest entry out, so the mod builds with no NeroEconomy artifact at all.
// Per-MC override neroeconomy_compat_<mc> wins.
val economyOn = (rootFindProp("neroeconomy_compat_$mc") ?: rootFindProp("neroeconomy_compat") ?: "true").trim() == "true"
val economyVersion = rootProp("neroeconomy_version")
// A cell neroeconomy has no build for compiles against a neighbouring line (neroeconomy_mc_* in gradle.properties).
val neroeconomyMc = (findProperty("neroeconomy_mc_neoforge_$mc") ?: findProperty("neroeconomy_mc_$mc") ?: mc).toString()
if (!economyOn) {
    sourceSets.main.get().java.exclude("za/co/neroland/neroarcade/compat/economy/bridge/NeroEconomyCoinOp.java")
    sourceSets.main.get().resources.exclude("META-INF/services/za.co.neroland.neroarcade.compat.economy.CoinOpSeam")
}

dependencies {
    if (economyOn) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:$economyVersion")
        // Dev clients load NeroEconomy only with -PwithNeroEconomy; the default run proves it stays optional.
        if (project.hasProperty("withNeroEconomy")) {
            runtimeOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$neroeconomyMc:$economyVersion")
        }
    }
}

// The optional NeroEconomy entry (floor = the compiled version), or "" when neroeconomy_compat=false.
node.tokens["neroeconomy_dep"] = if (economyOn) "\n# NeroEconomy - OPTIONAL: coin-op play and paid downloads when present (economy.coinOp, off by default).\n[[dependencies.${rootProp("mod_id")}]]\nmodId = \"neroeconomy\"\ntype = \"optional\"\nversionRange = \"[$economyVersion,)\"\nordering = \"AFTER\"\nside = \"BOTH\"\n" else ""
