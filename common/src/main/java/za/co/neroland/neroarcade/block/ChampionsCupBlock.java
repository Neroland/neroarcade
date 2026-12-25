package za.co.neroland.neroarcade.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

import za.co.neroland.neroarcade.compat.PlayerMessages;
import za.co.neroland.neroarcade.item.CupEngraving;
import za.co.neroland.neroarcade.registry.ModDataComponents;
import za.co.neroland.neroarcade.tournament.ChampionsCupBlockEntity;

/**
 * A Champion's Cup ({@code neroarcade:champions_cup}, {@code _silver}, {@code _bronze}): a tournament trophy to put on
 * show. Use reads it out; a sneaking use with an empty hand wipes the name for good.
 */
public class ChampionsCupBlock extends FacingBlock implements EntityBlock {

    public static final MapCodec<ChampionsCupBlock> CODEC = BlockCodecs.simple(ChampionsCupBlock::new);

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 15, 13);

    public ChampionsCupBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    // No @Override: codec() is abstract up to 26.2 and no longer declared on the supertype in 26.3.
    protected MapCodec<ChampionsCupBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof ChampionsCupBlockEntity cup) {
            cup.engrave(ModDataComponents.readCup(stack));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ChampionsCupBlockEntity cup) {
            CupEngraving engraving = cup.engraving();
            if (player.isSecondaryUseActive() && !engraving.name().isEmpty()) {
                cup.engrave(engraving.withoutName());
                PlayerMessages.overlay(player, Component.translatable("neroarcade.cup.wiped"));
            } else {
                PlayerMessages.overlay(player, engraving.blank() ? Component.translatable("neroarcade.cup.blank")
                        : engraving.name().isEmpty() ? Component.translatable("neroarcade.cup.game", engraving.game())
                        : Component.translatable("neroarcade.cup.full", engraving.name(), engraving.game()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChampionsCupBlockEntity(pos, state);
    }

    // Before 1.21.5 a block entity gets no preRemoveSideEffects(..) call on real removal; run it from here.
    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChampionsCupBlockEntity be) {
            be.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
