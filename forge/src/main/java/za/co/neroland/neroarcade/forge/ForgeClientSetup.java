package za.co.neroland.neroarcade.forge;

import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
//? if <26.4 {
/*import net.minecraftforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
//? if <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
*///?}

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.client.ArcadeClient;
import za.co.neroland.neroarcade.client.GalleryCapture;
import za.co.neroland.neroarcade.client.input.ArcadeKeys;
import za.co.neroland.neroarcade.client.render.ArcadeCabinetRenderer;
import za.co.neroland.neroarcade.client.render.DuplicatorRenderer;
import za.co.neroland.neroarcade.client.render.ExchangeRenderer;
import za.co.neroland.neroarcade.client.render.HoloProjectorRenderer;
import za.co.neroland.neroarcade.client.render.GameBenchRenderer;
import za.co.neroland.neroarcade.client.render.MarqueeScreenRenderer;
import za.co.neroland.neroarcade.client.render.TournamentDeskRenderer;
import za.co.neroland.neroarcade.client.screen.DuplicatorScreen;
import za.co.neroland.neroarcade.client.screen.ExchangeScreen;
import za.co.neroland.neroarcade.client.screen.GameBenchScreen;
import za.co.neroland.neroarcade.client.screen.TournamentDeskScreen;
import za.co.neroland.neroarcade.network.ArcadeNetwork;
import za.co.neroland.neroarcade.registry.ModBlockEntities;
import za.co.neroland.neroarcade.registry.ModMenus;

/**
 * Forge client-only setup: the Game Bench screen, the cabinet screen renderer, the seated-player HUD layer, the
 * arcade key mappings, the client tick and the disconnect reset. Loaded only on the physical client (the entry
 * point gates on {@code Dist.CLIENT}), so client classes never reach a dedicated server.
 */
public final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    /** Forge 26.x: each event class owns a static {@code BUS}; the client-setup event lives on the mod bus group. */
    public static void init(FMLJavaModLoadingContext context) {
        ArcadeClient.init();
        //? if >=26.4 {
        // 26.4: screens and block-entity renderers are client registries with no Forge register event.
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(() -> {
            ForgeClientRegistries.screen(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            ForgeClientRegistries.screen(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            ForgeClientRegistries.screen(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
            ForgeClientRegistries.screen(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(),
                    ctx -> new ArcadeCabinetRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(),
                    ctx -> new MarqueeScreenRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(),
                    ctx -> new DuplicatorRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(),
                    ctx -> new ExchangeRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.HOLO_PROJECTOR.get(),
                    ctx -> new HoloProjectorRenderer());
            ForgeClientRegistries.blockEntityRenderer(ModBlockEntities.TOURNAMENT_DESK.get(),
                    ctx -> new TournamentDeskRenderer());
        }));
        //?} else if >=1.21.9 {
        /*FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            MenuScreens.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            MenuScreens.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
            MenuScreens.register(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
        }));
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.HOLO_PROJECTOR.get(), ctx -> new HoloProjectorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.TOURNAMENT_DESK.get(), ctx -> new TournamentDeskRenderer());
        });
        *///?}
        //? if >=1.21.9 {
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            ArcadeKeys.all().forEach(event::register);
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            ArcadeClient.tick();
        });
        // the client-only /nsarcgallery capture and /nsarcber
        RegisterClientCommandsEvent.BUS.addListener(event -> {
            GalleryCapture.registerClientCommands(event.getDispatcher());
        });
        // A new session starts from a clean client mirror.
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> {
            ArcadeNetwork.clearClientCaches();
        });
        //?} else if >=1.21.6 {
        /*// Forge 1.21.6-1.21.8: the mod-bus events are reached through getBus(modBusGroup).
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            MenuScreens.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            MenuScreens.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
            MenuScreens.register(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
        }));
        EntityRenderersEvent.RegisterRenderers.getBus(context.getModBusGroup()).addListener(event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.HOLO_PROJECTOR.get(), ctx -> new HoloProjectorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.TOURNAMENT_DESK.get(), ctx -> new TournamentDeskRenderer());
        });
        RegisterKeyMappingsEvent.getBus(context.getModBusGroup()).addListener(event -> {
            ArcadeKeys.all().forEach(event::register);
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            ArcadeClient.tick();
        });
        // the client-only /nsarcgallery capture and /nsarcber
        RegisterClientCommandsEvent.BUS.addListener(event -> {
            GalleryCapture.registerClientCommands(event.getDispatcher());
        });
        // A new session starts from a clean client mirror.
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> {
            ArcadeNetwork.clearClientCaches();
        });
        *///?} else {
        /*// Before Forge's EventBus 7 (1.21.6): mod-lifecycle events on the mod's own event bus, game events on
        // the global MinecraftForge.EVENT_BUS.
        IEventBus modBus = context.getModEventBus();
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
            MenuScreens.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
            MenuScreens.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
            MenuScreens.register(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
        }));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.HOLO_PROJECTOR.get(), ctx -> new HoloProjectorRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.TOURNAMENT_DESK.get(), ctx -> new TournamentDeskRenderer());
        });
        modBus.addListener((RegisterKeyMappingsEvent event) -> ArcadeKeys.all().forEach(event::register));
        //? if >=1.20.5 {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ArcadeClient.tick());
        //?} else {
        /^MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ArcadeClient.tick();
            }
        });
        ^///?}
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCapture.registerClientCommands(event.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                ArcadeNetwork.clearClientCaches());
        *///?}
        // The HUD layer's event is missing from some older Forge builds of a supported major; register it from a
        // separate class, only when the event exists, so its absence cannot crash mod construction.
        registerHudLayer(context);
        // Before 1.21.4 item tints come from item colour handlers (no item model definitions).
        //? if <1.21.4 {
        /*context.getModEventBus().addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) ->
                event.register(za.co.neroland.neroarcade.client.ArcadeItemColours::colour,
                za.co.neroland.neroarcade.registry.ModItems.CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.MODULE_CHIP.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CHIP.get()));
        *///?}
    }

    /**
     * Registers the seated-player HUD layer through {@link ForgeHudOverlays} when this Forge build has the overlay
     * event. Without it the arcade still works, minus the HUD; a warning names the cause (no personal data).
     */
    private static void registerHudLayer(FMLJavaModLoadingContext context) {
        try {
            Class.forName(ForgeHudOverlays.EVENT_CLASS, false, ForgeClientSetup.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            NeroArcadeCommon.LOGGER.warn("[NeroArcade] This Forge build has no GUI overlay layer event; the arcade HUD"
                    + " is disabled. Update Forge to the latest build for your Minecraft version.");
            return;
        }
        try {
            ForgeHudOverlays.register(context);
        } catch (LinkageError e) {
            NeroArcadeCommon.LOGGER.warn("[NeroArcade] Could not register the arcade HUD layer on this Forge build ({});"
                    + " the HUD is disabled.", e.getClass().getSimpleName());
        }
    }
}
