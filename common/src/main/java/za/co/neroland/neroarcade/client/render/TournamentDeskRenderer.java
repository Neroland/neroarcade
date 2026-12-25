package za.co.neroland.neroarcade.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.block.FacingBlock;
import za.co.neroland.neroarcade.client.ArcadeClientConfig;
import za.co.neroland.neroarcade.client.ArcadeColours;
import za.co.neroland.neroarcade.client.match.ClientMatches;
import za.co.neroland.neroarcade.tournament.TournamentDeskBlockEntity;

/**
 * The Tournament Desk's own screen: the bracket (or the ranking of a score attack) on the panel that stands at the
 * back of the desk, through the shared {@link CabinetScreens} pool. Culled past {@link RenderPlan#PROP_RANGE} blocks
 * (or the client's shorter screen range) and behind the panel. CLIENT-ONLY.
 */
public class TournamentDeskRenderer implements BlockEntityRenderer<TournamentDeskBlockEntity, TournamentDeskRenderer.State> {

    /** The panel's glass, in model px on a north-facing desk: 12 px square, a hair in front of the frame. */
    private static final float GLASS_Z = 9.95F;
    private static final float GLASS_LEFT = 14F;
    private static final float GLASS_RIGHT = 2F;
    private static final float GLASS_BOTTOM = 11F;
    private static final float GLASS_TOP = 23F;

    /** What the desk draws this frame. */
    public static class State extends BlockEntityRenderState {
        public int quarterTurns;
        public @Nullable Identifier screen;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return Math.min(RenderPlan.PROP_RANGE, ArcadeClientConfig.screenRenderRange());
    }

    /** NeoForge frustum hook (IBlockEntityRendererExtension); inert on Fabric/Forge, so no {@code @Override}. */
    public AABB getRenderBoundingBox(TournamentDeskBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1.6, pos.getZ() + 1);
    }

    private static Direction facing(BlockState state) {
        return state.hasProperty(FacingBlock.FACING) ? state.getValue(FacingBlock.FACING) : Direction.NORTH;
    }

    @Override
    public boolean shouldRender(TournamentDeskBlockEntity be, Vec3 cameraPos) {
        BlockPos pos = be.getBlockPos();
        double dx = cameraPos.x - pos.getX() - 0.5;
        double dz = cameraPos.z - pos.getZ() - 0.5;
        Direction facing = facing(be.getBlockState());
        boolean seen = RenderPlan.inRange(dx, cameraPos.y - pos.getY() - 1, dz, getViewDistance())
                && dx * facing.getStepX() + dz * facing.getStepZ() > -0.25;
        if (!seen) {
            ArcadeBerStats.culled();
        }
        return seen;
    }

    @Override
    public void extractRenderState(TournamentDeskBlockEntity be, State s, float partialTick, Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTick, cameraPos, breakProgress);
        ArcadeBerStats.frame(be.getLevel() == null ? 0L : be.getLevel().getGameTime(), partialTick);
        long t0 = ArcadeBerStats.start();
        s.quarterTurns = ArcadeCabinetRenderer.quarterTurns(facing(be.getBlockState()));
        s.screen = CabinetScreens.prepareDesk(be, ClientMatches.now());
        ArcadeBerStats.stop(t0);
    }

    @Override
    public void submit(State s, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Identifier screen = s.screen;
        if (screen == null) {
            return;
        }
        ArcadeBerStats.submitted();
        int q = s.quarterTurns;
        collector.order(1).submitCustomGeometry(poseStack, ArcadeCabinetRenderer.renderType(screen),
                (pose, c) -> ArcadeQuads.wall(c, pose, q, GLASS_Z, GLASS_LEFT, GLASS_RIGHT, GLASS_BOTTOM, GLASS_TOP,
                        new float[] {0F, 0F, 1F, 1F}, 0xFFFFFFFF, ArcadeColours.FULL_BRIGHT, false));
        ArcadeBerStats.vertices(RenderPlan.QUAD);
    }
}
