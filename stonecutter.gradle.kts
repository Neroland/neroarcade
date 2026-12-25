import za.co.neroland.gradle.jsonMap

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects) is za.co.neroland.controller; this file holds what
// NeroArcade does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // NeroEconomy (optional coin-op bridge) from GitHub Packages when credentials are present.
    sibling("neroeconomy")
    wikiResources = true
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    // Obfuscated Fabric lines: 1.20.x shares the 1.21.1 access widener.
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    legacyItemModels = false
    legacyLootMatchTool = false
    // No syncModels / genAssets helpers.
    syncModels = false
    genAssetsScripts = emptyList()

    // Module chip recipes before 1.21.2: the chip result carries the numeric custom_model_data of the matching
    // module_chip model override (1.21.4 switched to strings). Before 1.20.5 there are no item components at all,
    // so the result loses them and a chip recipe is wrapped in neroarcade:chip_shapeless, which sets the module id.
    legacyRecipes {
        transform { json, _ ->
            val result = json["result"] as? Map<*, *> ?: return@transform
            val legacyResult = result["item"] != null
            if ((if (legacyResult) result["item"] else result["id"]) == "neroarcade:module_chip") {
                val chipModel = jsonMap(groovy.json.JsonSlurper().parse(
                        rootProject.file("common/src/main/resources/assets/neroarcade/models/item/module_chip.json")))
                val numbers = (chipModel["overrides"] as List<*>).associate { o ->
                    val override = jsonMap(o)
                    (override["model"] as String).substring("neroarcade:item/module_chip_".length) to
                            jsonMap(override["predicate"])["custom_model_data"]
                }
                val components = jsonMap(result["components"])
                val modelData = jsonMap(components["minecraft:custom_model_data"])
                components["minecraft:custom_model_data"] = numbers[(modelData["strings"] as List<*>).first() as String]
                        ?: throw GradleException("Missing legacy chip model for ${json["result"]}")
            }
            if (legacyResult) {
                val moduleId = (jsonMap(result).remove("components") as Map<*, *>?)?.get("neroarcade:module_id")
                if (moduleId != null) {
                    val recipe = LinkedHashMap(json)
                    json.clear()
                    json["type"] = "neroarcade:chip_shapeless"
                    json["recipe"] = recipe
                    json["module"] = moduleId
                }
            }
        }
    }

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.5", """protected void extractWidgetRenderState\(""", "public void renderWidget(")
    rename("1.20.2", """boolean mouseScrolled\(double x, double y, double scrollX, double scrollY\)""", "boolean mouseScrolled(double x, double y, double scrollY)")
    rename("1.20.5", """\.normal\(pose, nx, ny, nz\)""", ".normal(pose.normal(), nx, ny, nz)")
    rename("1.20.5", """Value(Input|Output)\.of\(tag, registries\)""", "Value\$1.of(tag, null)")
    rename("1.20.5", """Item\.TooltipContext context, (java\.util\.List<Component> lines)""", "net.minecraft.world.level.Level level, \$1")
    rename("1.20.5", """\.appendHoverText\(stack, context, lines, flag\)""", ".appendHoverText(stack, level, lines, flag)")
    rename("1.20.5", """\bprotected InteractionResult useWithoutItem\(BlockState state, Level level, BlockPos pos, Player player,\s*BlockHitResult hit\)""", "public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit)")
    rename("1.20.5", """\bprotected ([\w.]+ (?:getRenderShape|getShape|rotate|mirror|onRemove|updateShape|hasAnalogOutputSignal|getAnalogOutputSignal|getDestroyProgress)\()""", "public \$1")
    rename("1.20.3", """BlockState playerWillDestroy\(""", "void playerWillDestroy(")
    rename("1.20.3", """return super\.playerWillDestroy\(""", "super.playerWillDestroy(")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """CompoundTag getUpdateTag\((?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """ContainerHelper\.(saveAllItems|loadAllItems)\((\w+), ([\w.]+(?:\(\))?), registries\)""", "ContainerHelper.\$1(\$2, \$3)")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)); before
    // it the method does not exist and the id comes from registration alone.
    rename("1.21.2", """\.setId\(key\)""", "")
    // --- NeroArcade additions ---
    // 1.21.11 moved RenderType into renderer.rendertype and its factories into RenderTypes.
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes;\r?\n""", "")
    rename("1.21.11", """net\.minecraft\.client\.renderer\.rendertype\.RenderType\b""", "net.minecraft.client.renderer.RenderType")
    rename("1.21.11", """\bRenderTypes\.(entity\w*)\(""", "RenderType.\$1(")
    // 26.1 moved CameraRenderState into renderer.state.level, and renamed GuiGraphics' centred text and outline.
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState""", "net.minecraft.client.renderer.state.CameraRenderState")
    rename("26.1", """\bg\.centeredText\(""", "g.drawCenteredString(")
    // GuiGraphics' outline was renderOutline, except on 1.21.9-1.21.10 (submitOutline).
    rename("1.21.11", """\bg\.outline\(""", "g.submitOutline(")
    rename("1.21.9", """\bg\.submitOutline\(""", "g.renderOutline(")
    rename("26.1", """\bg\.outline\(""", "g.renderOutline(")
    // Before 1.21.9 block-entity renderers draw from one render(..) call; the client/render/compat look-alikes
    // run the renderers' extract + submit steps from it (see LegacyBlockEntityRenderer).
    rename("1.21.9", """import net\.minecraft\.client\.renderer\.(?:blockentity\.state\.|feature\.|state\.)?(SubmitNodeCollector|BlockEntityRenderState|ModelFeatureRenderer|CameraRenderState);""", "import za.co.neroland.neroarcade.client.render.compat.\$1;")
    rename("1.21.9", """implements(\s+)BlockEntityRenderer<""", "implements\$1za.co.neroland.neroarcade.client.render.compat.LegacyBlockEntityRenderer<")
    rename("1.21.9", """\bBlockEntityRenderer\.super\.""", "za.co.neroland.neroarcade.client.render.compat.LegacyBlockEntityRenderer.super.")
    // 26.1 renamed the GUI render passes to extract*; before it container screens draw through renderBg(..)
    // (client/screen/compat/LegacyContainerScreen runs the screens' extractContents(..) from there).
    rename("26.1", """extends(\s+)AbstractContainerScreen<""", "extends\$1za.co.neroland.neroarcade.client.screen.compat.LegacyContainerScreen<")
    rename("26.1", """\bextractLabels\(""", "renderLabels(")
    rename("26.1", """\bextractWidgetRenderState\(""", "renderWidget(")
    // 1.21.9 added KeyEvent / MouseButtonEvent / MouseButtonInfo; client/input/compat has look-alikes for the
    // older lines (the overriding methods themselves are //? blocks).
    rename("1.21.9", """\bnet\.minecraft\.client\.input\.(KeyEvent|MouseButtonEvent|MouseButtonInfo)\b""", "za.co.neroland.neroarcade.client.input.compat.\$1")
    // 1.21.9's authlib made GameProfile a record (name()); before it the accessor is getName().
    rename("1.21.9", """getGameProfile\(\)\.name\(\)""", "getGameProfile().getName()")
    // 1.21.11 replaced the integer permission levels with PermissionCheck; before it, ask for level 2 directly.
    rename("1.21.11", """Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\.test\((\w+)\.createCommandSourceStack\(\)\)""", "\$1.hasPermissions(Commands.LEVEL_GAMEMASTERS)")
    rename("1.21.11", """\.requires\(Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\)""", ".requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS))")
    // 1.21.5 renamed Entity.moveTo(x, y, z, yaw, pitch) to snapTo.
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    // ServerPlayer.level() returns the ServerLevel from 1.21.6; before it that is serverLevel().
    rename("1.21.6", """\bServerLevel (\w+) = (\w+)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();")
    rename("1.21.6", """\bplayer\.level\(\)\.players\(\)""", "player.serverLevel().players()")
    // 1.21.2 added Item.Properties.useBlockDescriptionPrefix(); before it a BlockItem already uses the block's name.
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
}

// Before 1.21.9 the ring arena chip recipe uses minecraft:chain (renamed iron_chain in 1.21.9).
subprojects {
    afterEvaluate {
        val sc = extensions.findByType<dev.kikugie.stonecutter.build.StonecutterBuildExtension>()
        if (sc != null && sc.eval(sc.current.version, "<1.21.9")) {
            tasks.named<ProcessResources>("processResources") {
                inputs.property("ringChipChain", "minecraft:chain")
                filesMatching(listOf("data/neroarcade/recipe/module_chip_arena_ring_24.json",
                        "data/neroarcade/recipes/module_chip_arena_ring_24.json")) {
                    filter { line: String -> line.replace("minecraft:iron_chain", "minecraft:chain") }
                }
            }
        }
    }
}
