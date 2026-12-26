package za.co.neroland.neroarcade.demo;

//? if >=26.3 {
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.bench.BenchSlots;
import za.co.neroland.neroarcade.bench.GameBenchBlockEntity;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.block.Half;
import za.co.neroland.neroarcade.command.GalleryCommands;
import za.co.neroland.neroarcade.command.GalleryLayout;
import za.co.neroland.neroarcade.duplicator.CartridgeDuplicatorBlockEntity;
import za.co.neroland.neroarcade.duplicator.DuplicatorMenu;
import za.co.neroland.neroarcade.exchange.ExchangeStore;
import za.co.neroland.neroarcade.game.GameDef;
import za.co.neroland.neroarcade.game.ValidationError;
import za.co.neroland.neroarcade.item.CartridgeItem;
import za.co.neroland.neroarcade.item.ModuleChips;
import za.co.neroland.neroarcade.module.ArcadeModule;
import za.co.neroland.neroarcade.module.ModuleRegistry;
import za.co.neroland.neroarcade.module.ModuleType;
import za.co.neroland.neroarcade.registry.ModBlocks;
import za.co.neroland.neroarcade.registry.ModItems;
import za.co.neroland.neroarcade.runtime.Replay;
import za.co.neroland.neroarcade.runtime.ShippedReplays;
import za.co.neroland.neroarcade.tournament.BracketView;
import za.co.neroland.neroarcade.tournament.Tournament;
import za.co.neroland.neroarcade.tournament.TournamentDeskBlockEntity;

// NeroArcade's exhibit in a Neroland Core Nero Mods Demo world: six stops along the path through the middle of the
// plot. North: the gallery's four-cabinet link row under a Marquee Screen, and three solo cabinets. South: a Game Bench
// with a game in its rack, a loaded Cartridge Duplicator and an Arcade Exchange listing the example games. East,
// across the path: a Holo-Arena one visitor can play from its Arena Pad, a Tournament Desk and the Champion's Cups. Every
// cartridge is a shipped one (no author, credit "Gallery"). Fixed offsets only, and nothing about the player is read or
// stored.
public final class NeroArcadeDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(48, 17);

    // The north stops face south across the path, the south stops face north; each stands in front of its back wall.
    private static final int NORTH_WALL = 1;
    private static final int NORTH_FRONT = 2;
    private static final int SOUTH_FRONT = 14;
    private static final int SOUTH_WALL = 15;

    private static final List<String> SOLO_GAMES = List.of("serpent_garden", "gunner_ring", "stack_nine");
    private static final String BENCH_GAME = "paddle_duel";
    private static final String COPY_GAME = "lane_hopper";
    // The arena: a sixteen by sixteen game for one player, its projector set into the path.
    private static final String ARENA_GAME = "serpent_garden";
    private static final int ARENA_X = 35;
    private static final int PATH_Z = 8;
    private static final int PAD_X = 43;
    private static final int PAD_Z = 11;
    private static final int EAST_FRONT = 45;
    private static final int EAST_WALL = 46;
    // What the display desk shows: a score attack with six entrants, number 4 called; no player is behind any of them.
    private static final BracketView SHOWCASE_SCORES = new BracketView(Tournament.Phase.RUNNING,
            Tournament.Format.SCORE_ATTACK, 6, 4, 0, 60, 0,
            new int[] {120, 90, 210, BracketView.WAITING, BracketView.WAITING, BracketView.WAITING});
    // The listing date of the exhibit's games in epoch seconds (2026-12-24): fixed, so every demo world is the same.
    private static final long LISTED_AT = 1_798_070_400L;

    public static void register() {
        try {
            DemoRegistry.register(new NeroArcadeDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroArcadeCommon.LOGGER.warn("[NeroArcade] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroArcadeCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.neroarcade.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID, "textures/item/cartridge_base.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.neroarcade.guide.1"),
                Component.translatable("demo.neroarcade.guide.2"),
                Component.translatable("demo.neroarcade.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        linkRow(ctx);
        soloCabinets(ctx);
        gameBench(ctx);
        duplicator(ctx);
        exchange(ctx);
        arena(ctx);
        tournament(ctx);
        arenaCables(ctx);
    }

    // --- north ------------------------------------------------------------------------------------------

    private static void linkRow(DemoBuildContext ctx) {
        floor(ctx, 2, 12, NORTH_WALL, 5);
        wall(ctx, 2, 12, NORTH_WALL, 6);
        // the row's cables run in the wall line; close the wall behind them
        for (int x = 5; x <= 10; x++) {
            for (int y = 1; y <= 3; y++) {
                ctx.set(ctx.at(x, y, NORTH_WALL - 1), Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        GalleryCommands.placeLinkRow(ctx.level(), ctx.at(6, 0, NORTH_FRONT - GalleryLayout.LINK_DZ));
        sign(ctx, "link", 7.5, 5.5, NORTH_FRONT + 1.0);
    }

    private static void soloCabinets(DemoBuildContext ctx) {
        floor(ctx, 15, 23, NORTH_WALL, 5);
        wall(ctx, 15, 23, NORTH_WALL, 2);
        for (int i = 0; i < SOLO_GAMES.size(); i++) {
            GalleryCommands.placeShowcaseCabinet(ctx.level(), ctx.at(16 + 2 * i, 1, NORTH_FRONT),
                    GalleryLayout.Facing.SOUTH, SOLO_GAMES.get(i));
        }
        List<ItemStack> library = new ArrayList<>();
        for (Replay replay : ShippedReplays.all().values()) {
            library.add(cartridge(replay.gameDef()));
        }
        barrel(ctx, 22, NORTH_FRONT, Direction.SOUTH, library);
        sign(ctx, "cabinets", 19.5, 4.0, NORTH_FRONT + 0.5);
    }

    // --- south ------------------------------------------------------------------------------------------

    private static void gameBench(DemoBuildContext ctx) {
        floor(ctx, 2, 12, 11, SOUTH_WALL);
        wall(ctx, 2, 12, SOUTH_WALL, 2);
        BlockPos pos = ctx.at(7, 1, SOUTH_FRONT);
        ctx.set(pos, ModBlocks.GAME_BENCH.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.NORTH));
        if (ctx.level().getBlockEntity(pos) instanceof GameBenchBlockEntity bench) {
            ShippedReplays.bySlug(BENCH_GAME).ifPresent(replay -> bench.showcaseLoad(replay.gameDef()));
            bench.inventory().setItem(BenchSlots.TRAY, new ItemStack(ModItems.BLANK_CARTRIDGE.get()));
        }
        // one chip of each of the ten slots on the wall, and every chip in the two barrels
        List<ItemStack> left = new ArrayList<>();
        List<ItemStack> right = new ArrayList<>();
        for (ModuleType type : ModuleType.values()) {
            List<ArcadeModule> chips = ModuleRegistry.byType(type);
            int slot = type.ordinal();
            // seen from the path (looking south) the first slot is on the left, which is east
            int x = slot < 5 ? 12 - slot : 11 - slot;
            GlowItemFrame frame = new GlowItemFrame(ctx.level(), ctx.at(x, 2, SOUTH_FRONT), Direction.NORTH);
            frame.setItem(ModuleChips.stackFor(chips.get(0)), false);
            ctx.level().addFreshEntity(frame);
            for (ArcadeModule chip : chips) {
                (slot < 5 ? left : right).add(ModuleChips.stackFor(chip));
            }
        }
        barrel(ctx, 9, SOUTH_FRONT, Direction.NORTH, left);
        barrel(ctx, 5, SOUTH_FRONT, Direction.NORTH, right);
        sign(ctx, "bench", 7.5, 4.0, SOUTH_FRONT + 0.5);
    }

    private static void duplicator(DemoBuildContext ctx) {
        floor(ctx, 15, 23, 11, SOUTH_WALL);
        wall(ctx, 15, 23, SOUTH_WALL, 2);
        BlockPos pos = ctx.at(16, 1, SOUTH_FRONT);
        ctx.set(pos, ModBlocks.CARTRIDGE_DUPLICATOR.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.NORTH));
        if (ctx.level().getBlockEntity(pos) instanceof CartridgeDuplicatorBlockEntity duplicator) {
            ShippedReplays.bySlug(COPY_GAME).ifPresent(replay -> duplicator.inventory()
                    .setItem(DuplicatorMenu.SLOT_ORIGINAL, cartridge(replay.gameDef())));
            duplicator.inventory().setItem(DuplicatorMenu.SLOT_BLANK,
                    new ItemStack(ModItems.BLANK_CARTRIDGE.get(), 16));
        }
        sign(ctx, "duplicator", 16.5, 4.0, SOUTH_FRONT + 0.5);
    }

    private static void exchange(DemoBuildContext ctx) {
        BlockState kiosk = ModBlocks.ARCADE_EXCHANGE.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.NORTH);
        place(ctx, ctx.at(21, 1, SOUTH_FRONT), kiosk.setValue(ArcadeBlockProperties.HALF, Half.LOWER));
        place(ctx, ctx.at(21, 2, SOUTH_FRONT), kiosk.setValue(ArcadeBlockProperties.HALF, Half.UPPER));
        List<GameDef> games = ShippedReplays.all().values().stream().map(Replay::gameDef).toList();
        ExchangeStore.get(ctx.server()).publishShowcase(ctx.server(), games, GalleryCommands.GALLERY_AUTHOR,
                ShippedReplays.CREDIT, LISTED_AT);
        List<ItemStack> blanks = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            blanks.add(new ItemStack(ModItems.BLANK_CARTRIDGE.get(), 16));
        }
        barrel(ctx, 22, SOUTH_FRONT, Direction.NORTH, blanks);
        sign(ctx, "exchange", 21.5, 4.0, SOUTH_FRONT + 0.5);
    }

    // --- east -------------------------------------------------------------------------------------------

    private static void arena(DemoBuildContext ctx) {
        floor(ctx, 27, 47, 0, 16);
        ctx.set(ctx.at(ARENA_X, 0, PATH_Z), ModBlocks.HOLO_PROJECTOR.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.WEST));
        ctx.set(ctx.at(PAD_X, 1, PAD_Z), ModBlocks.ARENA_PAD.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.WEST));
        sign(ctx, "arena", PAD_X + 0.5, 3.0, PAD_Z + 0.5);
    }

    private static void tournament(DemoBuildContext ctx) {
        // two thick: the cables stand in the inner layer
        for (int z = 0; z <= 7; z++) {
            for (int y = 1; y <= 5; y++) {
                ctx.set(ctx.at(EAST_WALL, y, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                ctx.set(ctx.at(EAST_WALL + 1, y, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        List<Block> cups = List.of(ModBlocks.CHAMPIONS_CUP.get(), ModBlocks.CHAMPIONS_CUP_SILVER.get(),
                ModBlocks.CHAMPIONS_CUP_BRONZE.get());
        for (int i = 0; i < cups.size(); i++) {
            ctx.set(ctx.at(EAST_FRONT, 1, i), Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            ctx.set(ctx.at(EAST_FRONT, 2, i), cups.get(i).defaultBlockState()
                    .setValue(ArcadeBlockProperties.FACING, Direction.WEST));
        }
        GalleryCommands.placeShowcaseCabinet(ctx.level(), ctx.at(EAST_FRONT, 1, 3), GalleryLayout.Facing.WEST,
                ARENA_GAME);
        BlockPos desk = ctx.at(EAST_FRONT, 1, 5);
        ctx.set(desk, ModBlocks.TOURNAMENT_DESK.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.WEST));
        if (ctx.level().getBlockEntity(desk) instanceof TournamentDeskBlockEntity display) {
            display.showcase(SHOWCASE_SCORES);
        }
        ctx.set(ctx.at(EAST_FRONT, 3, 5), ModBlocks.MARQUEE_SCREEN.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.WEST)
                .setValue(ArcadeBlockProperties.SCALE, GalleryLayout.MARQUEE_SCALE));
        sign(ctx, "tournament", EAST_FRONT - 0.5, 5.6, 3.5);
    }

    // One bus: under the path from the projector to the wall, up to the hub and the machines, and across to the pad.
    private static void arenaCables(DemoBuildContext ctx) {
        for (int x = ARENA_X; x <= EAST_WALL; x++) {
            cable(ctx, x, -1, PATH_Z);
        }
        cable(ctx, EAST_WALL, -1, 7);
        cable(ctx, EAST_WALL, -1, 6);
        cable(ctx, EAST_WALL, 0, 6);
        ctx.set(ctx.at(EAST_WALL, 1, 6), ModBlocks.LINK_BUS.get().defaultBlockState()
                .setValue(ArcadeBlockProperties.FACING, Direction.WEST));
        for (int z = 5; z >= 3; z--) {
            cable(ctx, EAST_WALL, 1, z);
        }
        cable(ctx, EAST_WALL, 2, 5);
        cable(ctx, EAST_WALL, 3, 5);
        for (int z = PATH_Z + 1; z <= PAD_Z; z++) {
            cable(ctx, PAD_X, -1, z);
        }
        cable(ctx, PAD_X, 0, PAD_Z);
    }

    // Joined to whatever already stands around it; what is set later joins it in turn.
    private static void cable(DemoBuildContext ctx, int x, int y, int z) {
        BlockPos pos = ctx.at(x, y, z);
        ctx.set(pos, Block.updateFromNeighbourShapes(ModBlocks.LINK_CABLE.get().defaultBlockState(), ctx.level(), pos));
    }

    // --- shared -----------------------------------------------------------------------------------------

    private static ItemStack cartridge(GameDef def) {
        try {
            return CartridgeItem.create(def);
        } catch (ValidationError tooLarge) {
            return ItemStack.EMPTY;
        }
    }

    // Set without neighbour updates: half a two-block machine would otherwise break before the other half is there.
    private static void place(DemoBuildContext ctx, BlockPos pos, BlockState state) {
        ctx.level().setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static void floor(DemoBuildContext ctx, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                ctx.set(ctx.at(x, 0, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
    }

    // A dark back wall with a lit Link Cable along its top. The cable touches no Link Bus, so it stays lit.
    private static void wall(DemoBuildContext ctx, int x0, int x1, int z, int height) {
        for (int x = x0; x <= x1; x++) {
            for (int y = 1; y <= height; y++) {
                ctx.set(ctx.at(x, y, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
            place(ctx, ctx.at(x, height + 1, z), ModBlocks.LINK_CABLE.get().defaultBlockState()
                    .setValue(ArcadeBlockProperties.WEST, x > x0)
                    .setValue(ArcadeBlockProperties.EAST, x < x1)
                    .setValue(ArcadeBlockProperties.ACTIVE, true));
        }
    }

    private static void barrel(DemoBuildContext ctx, int x, int z, Direction facing, List<ItemStack> items) {
        BlockPos pos = ctx.at(x, 1, z);
        ctx.set(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing));
        if (ctx.level().getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) {
                container.setItem(i, items.get(i));
            }
        }
    }

    // Two floating lines, the stop's name above what to try; y is the lower line.
    private static void sign(DemoBuildContext ctx, String stop, double x, double y, double z) {
        Vec3 at = Vec3.atLowerCornerOf(ctx.origin()).add(x, y, z);
        DemoBuildContext.label(ctx.level(), at.add(0.0, 0.3, 0.0),
                Component.translatable("demo.neroarcade." + stop + ".title"));
        DemoBuildContext.label(ctx.level(), at, Component.translatable("demo.neroarcade." + stop + ".try"));
    }
}
//?}
