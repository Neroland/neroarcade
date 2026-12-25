package za.co.neroland.neroarcade.tournament;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.neroarcade.item.CupEngraving;
import za.co.neroland.neroarcade.registry.ModBlockEntities;
import za.co.neroland.neroarcade.registry.ModDataComponents;

/**
 * A standing Champion's Cup: it keeps the engraving of its item and drops that item, engraved, when it goes. The
 * engraving stays on the server until somebody reads the cup.
 */
public class ChampionsCupBlockEntity extends BlockEntity {

    private static final String KEY_NAME = "name";
    private static final String KEY_GAME = "game";

    private CupEngraving engraving = CupEngraving.BLANK;

    public ChampionsCupBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHAMPIONS_CUP.get(), pos, state);
    }

    public CupEngraving engraving() {
        return engraving;
    }

    public void engrave(CupEngraving value) {
        engraving = value;
        setChanged();
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Called from the block's onRemove(..) before 1.21.5 (no such BlockEntity hook there).
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        if (level != null && !level.isClientSide()) {
            ItemStack stack = new ItemStack(state.getBlock());
            ModDataComponents.writeCup(stack, engraving);
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?}
        output.putString(KEY_NAME, engraving.name());
        output.putString(KEY_GAME, engraving.game());
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?}
        engraving = new CupEngraving(input.getStringOr(KEY_NAME, ""), input.getStringOr(KEY_GAME, ""));
    }
}
