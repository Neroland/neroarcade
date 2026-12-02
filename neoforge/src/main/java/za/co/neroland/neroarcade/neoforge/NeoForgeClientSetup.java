package za.co.neroland.neroarcade.neoforge;

import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
//?} else {
/*import net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent;
import net.neoforged.neoforge.event.TickEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if >=1.20.4 {
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.client.ArcadeClient;
import za.co.neroland.neroarcade.client.GalleryCapture;
import za.co.neroland.neroarcade.client.hud.ArcadeHud;
import za.co.neroland.neroarcade.client.input.ArcadeKeys;
import za.co.neroland.neroarcade.client.render.ArcadeCabinetRenderer;
import za.co.neroland.neroarcade.client.render.DuplicatorRenderer;
import za.co.neroland.neroarcade.client.render.ExchangeRenderer;
import za.co.neroland.neroarcade.client.render.GameBenchRenderer;
import za.co.neroland.neroarcade.client.render.MarqueeScreenRenderer;
import za.co.neroland.neroarcade.client.screen.DuplicatorScreen;
import za.co.neroland.neroarcade.client.screen.ExchangeScreen;
import za.co.neroland.neroarcade.client.screen.GameBenchScreen;
import za.co.neroland.neroarcade.network.ArcadeNetwork;
import za.co.neroland.neroarcade.registry.ModBlockEntities;
import za.co.neroland.neroarcade.registry.ModMenus;

/**
 * NeoForge client-only setup: the Game Bench screen, the cabinet screen renderer, the seated-player HUD layer, the
 * arcade key mappings, the client tick and the disconnect reset. Loaded only on the physical client (the entry point
 * gates on {@code Dist.CLIENT}), so client classes never reach a dedicated server.
 */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus, ModContainer modContainer) {
        ArcadeClient.init();
        //? if >=1.20.4 {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            event.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            event.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
        });
        //?} else {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
        }));
        *///?}
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
        });
        //? if >=1.20.5 {
        modEventBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID, "arcade_hud"), (g, delta) -> ArcadeHud.render(g)));
        //?} else {
        /*modEventBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAboveAll(
                Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID, "arcade_hud"),
                (gui, graphics, delta, width, height) -> ArcadeHud.render(graphics)));
        *///?}
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> ArcadeKeys.all().forEach(event::register));
        // Before 1.21.4 item tints come from item colour handlers (no item model definitions).
        //? if <1.21.4 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) ->
                event.register(za.co.neroland.neroarcade.client.ArcadeItemColours::colour,
                za.co.neroland.neroarcade.registry.ModItems.CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.MODULE_CHIP.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CHIP.get()));
        *///?}
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ArcadeClient.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ArcadeClient.tick();
            }
        });
        *///?}
        // the client-only /nsarcgallery capture and /nsarcber
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCapture.registerClientCommands(event.getDispatcher()));
        // A new session starts from a clean client mirror.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ArcadeNetwork.clearClientCaches());
    }
}
