package za.co.neroland.neroarcade.registry;

import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.block.ArcadeCabinetBlock;
import za.co.neroland.neroarcade.block.ArcadeExchangeBlock;
import za.co.neroland.neroarcade.block.ArenaPadBlock;
import za.co.neroland.neroarcade.block.CartridgeDuplicatorBlock;
import za.co.neroland.neroarcade.block.ChampionsCupBlock;
import za.co.neroland.neroarcade.block.GameBenchBlock;
import za.co.neroland.neroarcade.block.HoloProjectorBlock;
import za.co.neroland.neroarcade.block.LinkBusBlock;
import za.co.neroland.neroarcade.block.LinkCableBlock;
import za.co.neroland.neroarcade.block.MarqueeScreenBlock;
import za.co.neroland.neroarcade.block.TournamentDeskBlock;

/**
 * NeroArcade's thirteen blocks (004 "Registry ids"). The cabinet and the bench are live; the duplicator, exchange,
 * marquee, bus and cable place and render now and get their behaviour in Stage 4. Hardware is metal: a pickaxe
 * mines it ({@code minecraft:mineable/pickaxe}), no tool tier needed.
 */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroArcadeCommon.MOD_ID);

    public static final RegistryEntry<Block> ARCADE_CABINET = register(ArcadeIds.ARCADE_CABINET,
            key -> new ArcadeCabinetBlock(hardware(key).lightLevel(ArcadeCabinetBlock::lightOf)
                    //? if >=26.3 {
                    .pushReaction(PushReaction.IMMOVEABLE)
                    //?} else {
                    /*.pushReaction(PushReaction.BLOCK)
                    *///?}
            ));

    public static final RegistryEntry<Block> GAME_BENCH = register(ArcadeIds.GAME_BENCH,
            key -> new GameBenchBlock(hardware(key)));

    public static final RegistryEntry<Block> CARTRIDGE_DUPLICATOR = register(ArcadeIds.CARTRIDGE_DUPLICATOR,
            key -> new CartridgeDuplicatorBlock(hardware(key)));

    public static final RegistryEntry<Block> ARCADE_EXCHANGE = register(ArcadeIds.ARCADE_EXCHANGE,
            key -> new ArcadeExchangeBlock(hardware(key)
                    //? if >=26.3 {
                    .pushReaction(PushReaction.IMMOVEABLE)
                    //?} else {
                    /*.pushReaction(PushReaction.BLOCK)
                    *///?}
            ));

    public static final RegistryEntry<Block> MARQUEE_SCREEN = register(ArcadeIds.MARQUEE_SCREEN,
            key -> new MarqueeScreenBlock(hardware(key).lightLevel(state -> 7)));

    public static final RegistryEntry<Block> LINK_BUS = register(ArcadeIds.LINK_BUS,
            key -> new LinkBusBlock(hardware(key)));

    public static final RegistryEntry<Block> LINK_CABLE = register(ArcadeIds.LINK_CABLE,
            key -> new LinkCableBlock(BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.COLOR_CYAN)
                    //? if >=26.4 {
                    .strength(0.5F).noOcclusion().sound(BlockSoundSets.WOOL)));
                    //?} else {
                    /*.strength(0.5F).noOcclusion().sound(SoundType.WOOL)));
                    *///?}

    /** Set into the floor; its lens glows while it shows a game. */
    public static final RegistryEntry<Block> HOLO_PROJECTOR = register(ArcadeIds.HOLO_PROJECTOR,
            key -> new HoloProjectorBlock(hardware(key)
                    .lightLevel(state -> state.getValue(ArcadeBlockProperties.ACTIVE) ? 10 : 2)));

    public static final RegistryEntry<Block> ARENA_PAD = register(ArcadeIds.ARENA_PAD,
            key -> new ArenaPadBlock(hardware(key)
                    .lightLevel(state -> state.getValue(ArcadeBlockProperties.ACTIVE) ? 9
                            : state.getValue(ArcadeBlockProperties.LINKED) ? 4 : 0)));

    /** Holds a running tournament's prizes: explosions leave it alone. */
    public static final RegistryEntry<Block> TOURNAMENT_DESK = register(ArcadeIds.TOURNAMENT_DESK,
            key -> new TournamentDeskBlock(hardware(key).strength(3.0F, 1200.0F)
                    //? if >=26.3 {
                    .pushReaction(PushReaction.IMMOVEABLE)
                    //?} else {
                    /*.pushReaction(PushReaction.BLOCK)
                    *///?}
            ));

    public static final RegistryEntry<Block> CHAMPIONS_CUP = register(ArcadeIds.CHAMPIONS_CUP,
            key -> new ChampionsCupBlock(hardware(key)));
    public static final RegistryEntry<Block> CHAMPIONS_CUP_SILVER = register(ArcadeIds.CHAMPIONS_CUP_SILVER,
            key -> new ChampionsCupBlock(hardware(key)));
    public static final RegistryEntry<Block> CHAMPIONS_CUP_BRONZE = register(ArcadeIds.CHAMPIONS_CUP_BRONZE,
            key -> new ChampionsCupBlock(hardware(key)));

    private ModBlocks() {
    }

    private static RegistryEntry<Block> register(String name, Function<ResourceKey<Block>, Block> factory) {
        return BLOCKS.register(name, factory);
    }

    /** Arcade hardware: metal, a little tougher than wood, not see-through-culled (models are partial). */
    private static BlockBehaviour.Properties hardware(ResourceKey<Block> key) {
        return BlockBehaviour.Properties.of()
                .setId(key)
                .mapColor(MapColor.COLOR_BLACK)
                .strength(3.0F, 6.0F)
                .noOcclusion()
                //? if >=26.4 {
                .sound(BlockSoundSets.METAL);
                //?} else {
                /*.sound(SoundType.METAL);
                *///?}
    }

    /** Classload-forcing no-op (init step 3). */
    public static void init() {
    }
}
