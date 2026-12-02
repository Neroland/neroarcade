import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer and mixin refmap,
// common/ source, Maven publishing, Neroland Core, Sentry, JEI/EMI, mods.toml tokens, the wiki bundle, runs,
// ecjCheck - is za.co.neroland.forge; this file holds what NeroArcade does differently.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode
val mc = node.mc
fun rootProp(name: String): String = rootProject.property(name).toString()
fun rootFindProp(name: String): String? = rootProject.findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// NeroEconomy (optional coin-op bridge) - see neoforge/build.gradle.kts for the contract.
val economyOn = (rootFindProp("neroeconomy_compat_$mc") ?: rootFindProp("neroeconomy_compat") ?: "true").trim() == "true"
val economyVersion = rootProp("neroeconomy_version")
val neroeconomyMc = (findProperty("neroeconomy_mc_forge_$mc") ?: findProperty("neroeconomy_mc_$mc") ?: mc).toString()
if (!economyOn) {
    sourceSets.main.get().java.exclude("za/co/neroland/neroarcade/compat/economy/bridge/NeroEconomyCoinOp.java")
    sourceSets.main.get().resources.exclude("META-INF/services/za.co.neroland.neroarcade.compat.economy.CoinOpSeam")
}

dependencies {
    if (economyOn) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-forge-$neroeconomyMc:$economyVersion")
    }
}

node.tokens["neroeconomy_dep"] = if (economyOn) "\n# NeroEconomy - OPTIONAL: coin-op play and paid downloads when present (economy.coinOp, off by default).\n[[dependencies.${rootProp("mod_id")}]]\nmodId = \"neroeconomy\"\nmandatory = false\nversionRange = \"[$economyVersion,)\"\nordering = \"AFTER\"\nside = \"BOTH\"\n" else ""
