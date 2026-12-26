package za.co.neroland.neroarcade.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import za.co.neroland.nerolandcore.registry.BlockEntityTypeCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.bench.GameBenchBlockEntity;
import za.co.neroland.neroarcade.bus.HoloProjectorBlockEntity;
import za.co.neroland.neroarcade.bus.LinkBusBlockEntity;
import za.co.neroland.neroarcade.bus.MarqueeScreenBlockEntity;
import za.co.neroland.neroarcade.cabinet.ArcadeCabinetBlockEntity;
import za.co.neroland.neroarcade.cabinet.ArenaPadBlockEntity;
import za.co.neroland.neroarcade.duplicator.CartridgeDuplicatorBlockEntity;
import za.co.neroland.neroarcade.exchange.ArcadeExchangeBlockEntity;
import za.co.neroland.neroarcade.tournament.ChampionsCupBlockEntity;
import za.co.neroland.neroarcade.tournament.TournamentDeskBlockEntity;

/**
 * Block-entity types through Neroland Core's {@link RegistrationProvider}.
 *
 * <p><b>Fabric 26.1.2:</b> the two-argument {@code BlockEntityType} constructor is private there (public from 26.2;
 * NeoForge and Forge patch it public on every line), which is why {@code fabric/src/main/resources/
 * neroarcade.accesswidener} widens it — the NeroSecurity precedent. Built through Core's
 * {@link BlockEntityTypeCompat}, which also covers 1.21.1's three-argument constructor.
 */
public final class ModBlockEntities {

    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE, NeroArcadeCommon.MOD_ID);

    /** Lower half only. */
    public static final RegistryEntry<BlockEntityType<ArcadeCabinetBlockEntity>> ARCADE_CABINET =
            BLOCK_ENTITIES.register(ArcadeIds.ARCADE_CABINET,
                    key -> BlockEntityTypeCompat.create(ArcadeCabinetBlockEntity::new, ModBlocks.ARCADE_CABINET.get()));

    public static final RegistryEntry<BlockEntityType<GameBenchBlockEntity>> GAME_BENCH =
            BLOCK_ENTITIES.register(ArcadeIds.GAME_BENCH,
                    key -> BlockEntityTypeCompat.create(GameBenchBlockEntity::new, ModBlocks.GAME_BENCH.get()));

    /** The Link Bus hub: discovery and host election (runtime only, nothing saved). */
    public static final RegistryEntry<BlockEntityType<LinkBusBlockEntity>> LINK_BUS =
            BLOCK_ENTITIES.register(ArcadeIds.LINK_BUS,
                    key -> BlockEntityTypeCompat.create(LinkBusBlockEntity::new, ModBlocks.LINK_BUS.get()));

    /** The Marquee Screen: a viewer of its bus host's screen. */
    public static final RegistryEntry<BlockEntityType<MarqueeScreenBlockEntity>> MARQUEE_SCREEN =
            BLOCK_ENTITIES.register(ArcadeIds.MARQUEE_SCREEN,
                    key -> BlockEntityTypeCompat.create(MarqueeScreenBlockEntity::new, ModBlocks.MARQUEE_SCREEN.get()));

    /** The Cartridge Duplicator: two input slots, two output slots, the copy timer. */
    public static final RegistryEntry<BlockEntityType<CartridgeDuplicatorBlockEntity>> CARTRIDGE_DUPLICATOR =
            BLOCK_ENTITIES.register(ArcadeIds.CARTRIDGE_DUPLICATOR, key -> BlockEntityTypeCompat.create(
                    CartridgeDuplicatorBlockEntity::new, ModBlocks.CARTRIDGE_DUPLICATOR.get()));

    /** The Arcade Exchange kiosk (lower half only): the download tray. */
    public static final RegistryEntry<BlockEntityType<ArcadeExchangeBlockEntity>> ARCADE_EXCHANGE =
            BLOCK_ENTITIES.register(ArcadeIds.ARCADE_EXCHANGE, key -> BlockEntityTypeCompat.create(
                    ArcadeExchangeBlockEntity::new, ModBlocks.ARCADE_EXCHANGE.get()));

    /** The Holo-Projector: draws its bus host's match on the floor. */
    public static final RegistryEntry<BlockEntityType<HoloProjectorBlockEntity>> HOLO_PROJECTOR =
            BLOCK_ENTITIES.register(ArcadeIds.HOLO_PROJECTOR,
                    key -> BlockEntityTypeCompat.create(HoloProjectorBlockEntity::new, ModBlocks.HOLO_PROJECTOR.get()));

    /** The Arena Pad: a seat for a player who walks. */
    public static final RegistryEntry<BlockEntityType<ArenaPadBlockEntity>> ARENA_PAD =
            BLOCK_ENTITIES.register(ArcadeIds.ARENA_PAD,
                    key -> BlockEntityTypeCompat.create(ArenaPadBlockEntity::new, ModBlocks.ARENA_PAD.get()));

    /** The Tournament Desk: one cartridge, nine prizes, one tournament. */
    public static final RegistryEntry<BlockEntityType<TournamentDeskBlockEntity>> TOURNAMENT_DESK =
            BLOCK_ENTITIES.register(ArcadeIds.TOURNAMENT_DESK,
                    key -> BlockEntityTypeCompat.create(TournamentDeskBlockEntity::new, ModBlocks.TOURNAMENT_DESK.get()));

    /** The Champion's Cup in its three finishes: the engraving. */
    public static final RegistryEntry<BlockEntityType<ChampionsCupBlockEntity>> CHAMPIONS_CUP =
            BLOCK_ENTITIES.register(ArcadeIds.CHAMPIONS_CUP, key -> BlockEntityTypeCompat.create(
                    ChampionsCupBlockEntity::new, ModBlocks.CHAMPIONS_CUP.get(), ModBlocks.CHAMPIONS_CUP_SILVER.get(),
                    ModBlocks.CHAMPIONS_CUP_BRONZE.get()));

    private ModBlockEntities() {
    }

    /** Classload-forcing no-op (init step 3). */
    public static void init() {
    }
}
