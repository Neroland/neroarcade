package za.co.neroland.neroarcade.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//?} else {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
*///?}
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
//? if <26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
*///?}
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
*///?}
//? if <26.4 {
/*import net.minecraft.client.gui.screens.MenuScreens;
*///?}
import net.minecraft.resources.Identifier;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.client.ArcadeClient;
import za.co.neroland.neroarcade.client.GalleryCapture;
import za.co.neroland.neroarcade.client.hud.ArcadeHud;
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
 * Fabric client entry point for NeroArcade: clientbound receivers, the Game Bench screen, the cabinet screen
 * renderer, the seated-player HUD element, the arcade key mappings, the client tick and the disconnect reset.
 */
public final class NeroArcadeFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroArcadeCommon.LOGGER.info("[NeroArcade] Fabric client bootstrap");
        // Clientbound receivers (client-only API; the main entry point already registered the types).
        FabricArcadeNetwork.registerClient();
        ArcadeClient.init();
        //? if >=26.4 {
        // 26.4 keeps menu screens and block entity renderers in client registries, open until mod init ends.
        menuScreen(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
        menuScreen(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
        menuScreen(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
        menuScreen(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
        blockEntityRenderer(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
        blockEntityRenderer(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
        blockEntityRenderer(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
        blockEntityRenderer(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
        blockEntityRenderer(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
        blockEntityRenderer(ModBlockEntities.HOLO_PROJECTOR.get(), ctx -> new HoloProjectorRenderer());
        blockEntityRenderer(ModBlockEntities.TOURNAMENT_DESK.get(), ctx -> new TournamentDeskRenderer());
        //?} else {
        /*MenuScreens.register(ModMenus.GAME_BENCH.get(), GameBenchScreen::new);
        MenuScreens.register(ModMenus.CARTRIDGE_DUPLICATOR.get(), DuplicatorScreen::new);
        MenuScreens.register(ModMenus.ARCADE_EXCHANGE.get(), ExchangeScreen::new);
        MenuScreens.register(ModMenus.TOURNAMENT_DESK.get(), TournamentDeskScreen::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.ARCADE_CABINET.get(), ctx -> new ArcadeCabinetRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.MARQUEE_SCREEN.get(), ctx -> new MarqueeScreenRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.GAME_BENCH.get(), ctx -> new GameBenchRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.CARTRIDGE_DUPLICATOR.get(), ctx -> new DuplicatorRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.ARCADE_EXCHANGE.get(), ctx -> new ExchangeRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.HOLO_PROJECTOR.get(), ctx -> new HoloProjectorRenderer());
        BlockEntityRendererRegistry.register(ModBlockEntities.TOURNAMENT_DESK.get(), ctx -> new TournamentDeskRenderer());
        *///?}
        // the client-only /nsarcgallery capture and /nsarcber
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                GalleryCapture.registerClientCommands(dispatcher));
        //? if >=1.21.6 {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID, "arcade_hud"),
                //? if >=26.4 {
                graphics -> ArcadeHud.render(graphics));
                //?} else {
                /*(graphics, delta) -> ArcadeHud.render(graphics));
                *///?}
        //?} else {
        /*HudRenderCallback.EVENT.register((graphics, delta) -> ArcadeHud.render(graphics));
        *///?}
        //? if >=26.1 {
        ArcadeKeys.all().forEach(KeyMappingHelper::registerKeyMapping);
        //?} else {
        /*ArcadeKeys.all().forEach(KeyBindingHelper::registerKeyBinding);
        *///?}
        ClientTickEvents.END_CLIENT_TICK.register(mc -> ArcadeClient.tick());
        // Before 1.21.4 item tints come from item colour providers (no item model definitions).
        //? if <1.21.4 {
        /*net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register(
                za.co.neroland.neroarcade.client.ArcadeItemColours::colour,
                za.co.neroland.neroarcade.registry.ModItems.CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.MODULE_CHIP.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CARTRIDGE.get(),
                za.co.neroland.neroarcade.registry.ModItems.BLANK_CHIP.get());
        *///?}
        // A new session starts from a clean client mirror.
        // The event fires on the network thread; screen textures may only be freed on the render thread.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ArcadeNetwork::clearClientCaches));
    }
    //? if >=26.4 {

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void menuScreen(net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            void blockEntityRenderer(net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }
    //?}
}
