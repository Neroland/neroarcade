package za.co.neroland.neroarcade.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

import za.co.neroland.neroarcade.bus.HoloProjectorBlockEntity;
import za.co.neroland.neroarcade.registry.ModBlockEntities;

/**
 * The Holo-Projector ({@code neroarcade:holo_projector}): set into a floor and cabled to a Link Bus, it draws the
 * bus's game on the floor around it, one block per game cell. {@code active} lights its lens while a game is linked;
 * a comparator reads the match phase. It changes no block and holds nothing.
 */
public class HoloProjectorBlock extends FacingBlock implements EntityBlock {

    public static final MapCodec<HoloProjectorBlock> CODEC = BlockCodecs.simple(HoloProjectorBlock::new);

    public HoloProjectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)

                .setValue(ArcadeBlockProperties.ACTIVE, false));
    }

    // No @Override: codec() is abstract up to 26.2 and no longer declared on the supertype in 26.3.
    protected MapCodec<HoloProjectorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ArcadeBlockProperties.ACTIVE);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HoloProjectorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.HOLO_PROJECTOR.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<HoloProjectorBlockEntity>) (lvl, pos, st, m) -> m.serverTick();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    //? if >=1.21.9 {
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    //?} else {
    /*protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    *///?}
        return level.getBlockEntity(pos) instanceof HoloProjectorBlockEntity be ? be.signal() : 0;
    }

    // Before 1.21.5 a block entity gets no preRemoveSideEffects(..) call on real removal; run it from here.
    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HoloProjectorBlockEntity be) {
            be.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
