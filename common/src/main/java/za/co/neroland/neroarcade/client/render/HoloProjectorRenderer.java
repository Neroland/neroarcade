package za.co.neroland.neroarcade.client.render;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.client.hologram.HologramCache;
import za.co.neroland.nerolandcore.client.hologram.HologramRenderer;
import za.co.neroland.nerolandcore.client.hologram.HologramStyle;
import za.co.neroland.nerolandcore.client.mesh.QuadMesh;
import za.co.neroland.neroarcade.arena.ArenaFootprint;
import za.co.neroland.neroarcade.block.ArenaPadBlock;
import za.co.neroland.neroarcade.bus.HoloProjectorBlockEntity;
import za.co.neroland.neroarcade.client.ArcadeClientConfig;
import za.co.neroland.neroarcade.client.match.ClientMatches;
import za.co.neroland.neroarcade.client.screen.ArenaLayout;
import za.co.neroland.neroarcade.client.screen.ThemePalettes;

/**
 * The Holo-Arena: the match of the projector's bus drawn on the floor around it, one block per cell. The board is one
 * textured quad, walls are a cached hologram mesh and every entity is a pair of crossed quads. Nothing in the world
 * changes and nothing drawn here can be touched.
 *
 * <p>The two nearest arenas stand up; any other, and one with something built on it, is drawn flat on the floor.
 * Culled past {@link RenderPlan#ARENA_RANGE} blocks from the arena's edge (or the client's shorter screen range). It
 * is far larger than its block, so it asks to be drawn even while the projector itself is off screen. CLIENT-ONLY.
 */
public class HoloProjectorRenderer implements BlockEntityRenderer<HoloProjectorBlockEntity, HoloProjectorRenderer.State> {

    private static final int OBSTRUCTION_TICKS = 40;
    private static final int LARGEST_ARENA = 32;
    private static final HologramCache<Long> WALLS = new HologramCache<>(8);
    private static final NearestArenas NEAREST = new NearestArenas();
    private static final Map<Long, Obstruction> OBSTRUCTIONS = new HashMap<>();

    /** Whether something solid stood on the arena when last checked. */
    private record Obstruction(ArenaFootprint footprint, long checkedAt, boolean blocked) {
    }

    /** What the arena draws this frame; the meshes start at its north-west floor corner. */
    public static class State extends BlockEntityRenderState {
        public float x;
        public float z;
        public @Nullable Identifier floorTexture;
        public QuadMesh floor = QuadMesh.EMPTY;
        public QuadMesh walls = QuadMesh.EMPTY;
        public QuadMesh figures = QuadMesh.EMPTY;
        public @Nullable Identifier figureTexture;
        public HologramStyle style = HologramStyle.steady(-1);
    }

    /** Forgets every cached shape (disconnect, resource reload). */
    static void clear() {
        WALLS.clear();
        NEAREST.clear();
        OBSTRUCTIONS.clear();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return Math.min(RenderPlan.ARENA_RANGE, ArcadeClientConfig.screenRenderRange()) + LARGEST_ARENA / 2;
    }

    //? if >=1.21.6 {
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
    //?} else {
    /*@Override
    public boolean shouldRenderOffScreen(HoloProjectorBlockEntity be) {
        return true;
    }
    *///?}

    /** NeoForge frustum hook (IBlockEntityRendererExtension); inert on Fabric/Forge, so no {@code @Override}. */
    public AABB getRenderBoundingBox(HoloProjectorBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        int half = LARGEST_ARENA / 2;
        return new AABB(pos.getX() - half, pos.getY(), pos.getZ() - half, pos.getX() + half + 1, pos.getY() + 3,
                pos.getZ() + half + 1);
    }

    @Override
    public boolean shouldRender(HoloProjectorBlockEntity be, Vec3 cameraPos) {
        if (be.clientDisplayOf() == null) {
            return false;
        }
        BlockPos pos = be.getBlockPos();
        boolean near = RenderPlan.inRange(cameraPos.x - pos.getX() - 0.5, cameraPos.y - pos.getY() - 1,
                cameraPos.z - pos.getZ() - 0.5, getViewDistance());
        if (!near) {
            ArcadeBerStats.culled();
        }
        return near;
    }

    @Override
    public void extractRenderState(HoloProjectorBlockEntity be, State s, float partialTick, Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, cameraPos, breakProgress);
        s.floorTexture = null;
        s.floor = QuadMesh.EMPTY;
        s.walls = QuadMesh.EMPTY;
        s.figures = QuadMesh.EMPTY;
        s.figureTexture = null;
        Level level = be.getLevel();
        ArenaGeometry.Scene scene = level == null ? null : CabinetScreens.arenaScene(be);
        if (level == null || scene == null) {
            return;
        }
        ArcadeBerStats.frame(level.getGameTime(), partialTick);
        long t0 = ArcadeBerStats.start();
        long now = ClientMatches.now();
        BlockPos pos = be.getBlockPos();
        int width = scene.state().width();
        int height = scene.state().height();
        ArenaFootprint footprint = ArenaFootprint.around(pos.getX(), pos.getY(), pos.getZ(), width, height);
        double distanceSq = footprint.distanceToSqr(cameraPos.x, cameraPos.y, cameraPos.z);
        double range = Math.min(RenderPlan.ARENA_RANGE, ArcadeClientConfig.screenRenderRange());
        if (distanceSq > range * range) {
            ArcadeBerStats.culled();
            ArcadeBerStats.stop(t0);
            return;
        }
        boolean standing = NEAREST.offer(pos.asLong(), distanceSq, now) && !blocked(level, pos, footprint, now);
        s.x = footprint.minX() - pos.getX();
        s.z = footprint.minZ() - pos.getZ();
        s.floorTexture = CabinetScreens.prepareArenaFloor(be, scene, standing, now);
        ArenaLayout layout = ArenaLayout.of(width, height);
        float size = ArenaLayout.SCREEN;
        s.floor = ArenaGeometry.floor(width, height, layout.ox() / size, layout.oy() / size,
                (layout.ox() + width * layout.sx()) / size, (layout.oy() + height * layout.sy()) / size, -1);
        if (standing) {
            extractStanding(s, scene, pos, now + partialTick);
        }
        ArcadeBerStats.stop(t0);
    }

    private static void extractStanding(State s, ArenaGeometry.Scene scene, BlockPos pos, float ticks) {
        ThemePalettes.Theme theme = scene.map().theme();
        int width = scene.state().width();
        int height = scene.state().height();
        byte[] cells = ArenaGeometry.wallCells(scene.state());
        s.walls = WALLS.get(pos.asLong(), ArenaGeometry.version(cells, width, theme.ordinal()),
                () -> ArenaGeometry.walls(cells, width, height, glass(theme, ThemePalettes.WALL_LIGHT),
                        glass(theme, ThemePalettes.TEXT_DIM), glass(theme, ThemePalettes.PAWN),
                        glass(theme, ThemePalettes.SIGNATURE)));
        s.style = ArcadeClientConfig.scanlines()
                ? HologramStyle.sweeping(-1, 0, ArenaGeometry.WALL_HEIGHT, ticks, 80)
                : HologramStyle.steady(-1);
        s.figureTexture = CabinetScreens.prepareFigures(scene.map(), (long) ticks);
        s.figures = s.figureTexture == null ? QuadMesh.EMPTY
                : ArenaGeometry.figures(scene.state(), scene.map(), scene.positions(), scene.walkingSeat(), ticks);
    }

    /** A palette colour as hologram glass. */
    private static int glass(ThemePalettes.Theme theme, int index) {
        return 0xA0000000 | theme.colour(index) & 0xFFFFFF;
    }

    /**
     * True while a block someone could walk into stands on the arena, up to three blocks above the floor. Arena Pads
     * do not count. Looked at every two seconds.
     */
    private static boolean blocked(Level level, BlockPos pos, ArenaFootprint footprint, long now) {
        Obstruction known = OBSTRUCTIONS.get(pos.asLong());
        if (known != null && known.footprint().equals(footprint) && now >= known.checkedAt()
                && now - known.checkedAt() < OBSTRUCTION_TICKS) {
            return known.blocked();
        }
        if (OBSTRUCTIONS.size() > 64) {
            OBSTRUCTIONS.clear();
        }
        boolean blocked = solidOn(level, footprint);
        OBSTRUCTIONS.put(pos.asLong(), new Obstruction(footprint, now, blocked));
        return blocked;
    }

    private static boolean solidOn(Level level, ArenaFootprint f) {
        for (BlockPos at : BlockPos.betweenClosed(f.minX(), f.floorY(), f.minZ(), f.minX() + f.width() - 1,
                f.floorY() + ArenaFootprint.CLEAR_HEIGHT - 1, f.minZ() + f.height() - 1)) {
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && !(state.getBlock() instanceof ArenaPadBlock)
                    && !state.getCollisionShape(level, at).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void submit(State s, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Identifier floorTexture = s.floorTexture;
        if (floorTexture == null) {
            return;
        }
        long t0 = ArcadeBerStats.start();
        ArcadeBerStats.submitted();
        poseStack.pushPose();
        poseStack.translate(s.x, 1.02F, s.z);
        QuadMesh floor = s.floor;
        QuadMesh figures = s.figures;
        QuadMesh walls = s.walls;
        HologramStyle style = s.style;
        HologramStyle steady = HologramStyle.steady(-1);
        collector.order(1).submitCustomGeometry(poseStack, HologramRenderer.renderType(floorTexture),
                (pose, c) -> HologramRenderer.draw(floor, steady, pose, c));
        Identifier figureTexture = s.figureTexture;
        if (figureTexture != null && !figures.isEmpty()) {
            collector.order(2).submitCustomGeometry(poseStack, HologramRenderer.renderType(figureTexture),
                    (pose, c) -> HologramRenderer.draw(figures, steady, pose, c));
        }
        if (!walls.isEmpty()) {
            collector.order(3).submitCustomGeometry(poseStack, HologramRenderer.renderType(HologramRenderer.SCANLINES),
                    (pose, c) -> HologramRenderer.draw(walls, style, pose, c));
        }
        poseStack.popPose();
        ArcadeBerStats.vertices((floor.size() + figures.size() + walls.size()) * RenderPlan.QUAD);
        ArcadeBerStats.stop(t0);
    }
}
