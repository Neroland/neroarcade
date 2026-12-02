import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, fabric.mod.json tokens, the wiki bundle, the access widener, runs,
// ecjCheck - is za.co.neroland.fabric; this file holds what NeroArcade does differently.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val mc = node.mc
fun rootProp(name: String): String = rootProject.property(name).toString()
fun rootFindProp(name: String): String? = rootProject.findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// NeroEconomy (optional coin-op bridge) - see neoforge/build.gradle.kts for the contract.
val economyOn = (rootFindProp("neroeconomy_compat_$mc") ?: rootFindProp("neroeconomy_compat") ?: "true").trim() == "true"
val economyVersion = rootProp("neroeconomy_version")
val neroeconomyMc = (findProperty("neroeconomy_mc_fabric_$mc") ?: findProperty("neroeconomy_mc_$mc") ?: mc).toString()
if (!economyOn) {
    sourceSets.main.get().java.exclude("za/co/neroland/neroarcade/compat/economy/bridge/NeroEconomyCoinOp.java")
    sourceSets.main.get().resources.exclude("META-INF/services/za.co.neroland.neroarcade.compat.economy.CoinOpSeam")
}

dependencies {
    if (economyOn) {
        compileOnly("za.co.neroland.neroeconomy:neroeconomy-fabric-$neroeconomyMc:$economyVersion")
        // Dev clients load NeroEconomy only with -PwithNeroEconomy; the default run proves it stays optional.
        if (project.hasProperty("withNeroEconomy")) {
            runtimeOnly("za.co.neroland.neroeconomy:neroeconomy-fabric-$neroeconomyMc:$economyVersion")
        }
    }
}

// The optional NeroEconomy suggestion (floor = the compiled version), or "" when neroeconomy_compat=false.
node.tokens["neroeconomy_suggest"] = if (economyOn) ",\n  \"suggests\": {\n    \"neroeconomy\": \">=$economyVersion\"\n  }" else ""
