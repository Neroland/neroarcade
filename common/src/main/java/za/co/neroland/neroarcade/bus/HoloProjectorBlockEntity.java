package za.co.neroland.neroarcade.bus;

import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.arena.ArenaFootprint;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.cabinet.ArcadeCabinetBlockEntity;
import za.co.neroland.neroarcade.cabinet.BusPhase;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.registry.ModBlockEntities;

/**
 * The Holo-Projector: draws its bus host's match full size on the floor around it. It is a viewer like the Marquee
 * Screen (never an input source, never a seat) and changes no block; the drawing is entirely the client's. Persisted:
 * the bus id cache. Runtime: the host it mirrors, synced through the update tag, and the comparator signal.
 */
public class HoloProjectorBlockEntity extends BlockEntity {

    private static final String KEY_BUS = "bus";
    private static final String KEY_DISPLAY_OF = "display_of";

    private long busId;
    private @Nullable BlockPos displayOf;
    private @Nullable BlockPos clientDisplayOf;
    private boolean firstTick = true;
    private int signal;

    public HoloProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLO_PROJECTOR.get(), pos, state);
    }

    public long busId() {
        return busId;
    }

    public @Nullable BlockPos displayOf() {
        return displayOf;
    }

    /** Client side: the host this projector draws, or null (no bus, or a bus with no host). */
    public @Nullable BlockPos clientDisplayOf() {
        return clientDisplayOf;
    }

    /** The hub's assignment: {@code hostPos} null = a bus with no host. */
    public void assignBus(long newBusId, @Nullable BlockPos hostPos) {
        BlockPos display = hostPos == null ? null : hostPos.immutable();
        if (busId == newBusId && Objects.equals(displayOf, display)) {
            return;
        }
        busId = newBusId;
        displayOf = display;
        sync();
    }

    public void leaveBus(long fromBus) {
        if (busId == fromBus) {
            assignBus(0L, null);
        }
    }

    /** Server tick: asks the hub to pick it up after a load, and goes idle when the hub is gone. */
    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        String dim = serverLevel.dimension().identifier().toString();
        if (firstTick) {
            firstTick = false;
            BusRegistry.SERVER.markDirty(dim, busId);
            BusRegistry.SERVER.touch(dim, worldPosition);
        }
        if (serverLevel.getGameTime() % 20 == 0 && busId != 0 && BusRegistry.SERVER.get(dim, busId) == null) {
            leaveBus(busId);
        }
        if (serverLevel.getGameTime() % 4 == 0) {
            mirrorPhase(serverLevel);
        }
    }

    private @Nullable ArcadeCabinetBlockEntity host() {
        BlockPos at = displayOf;
        return at != null && level != null && level.isLoaded(at)
                && level.getBlockEntity(at) instanceof ArcadeCabinetBlockEntity host ? host : null;
    }

    /** Server side: the floor the host's game covers, or null without a readable game. */
    public @Nullable ArenaFootprint footprint() {
        ArcadeCabinetBlockEntity host = host();
        ResolvedGame game = host == null ? null : host.game();
        return game == null ? null
                : ArenaFootprint.of(game, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    /** The comparator output: 0 idle, 4 lobby, 8 countdown, 15 playing, 12 results. */
    public int signal() {
        return signal;
    }

    public static int signalOf(@Nullable BusPhase phase) {
        if (phase == null) {
            return 0;
        }
        return switch (phase) {
            case IDLE -> 0;
            case LOBBY -> 4;
            case COUNTDOWN -> 8;
            case PLAYING -> 15;
            case RESULTS -> 12;
        };
    }

    /** The lens lights while a game is linked; the comparator follows the match. */
    private void mirrorPhase(ServerLevel serverLevel) {
        ArcadeCabinetBlockEntity host = host();
        int now = signalOf(host == null ? null : host.shownPhase());
        if (now != signal) {
            signal = now;
            serverLevel.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        boolean lit = host != null && host.game() != null;
        BlockState state = getBlockState();
        if (state.hasProperty(ArcadeBlockProperties.ACTIVE) && state.getValue(ArcadeBlockProperties.ACTIVE) != lit) {
            serverLevel.setBlock(worldPosition, state.setValue(ArcadeBlockProperties.ACTIVE, lit), Block.UPDATE_CLIENTS);
        }
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Called from the block's onRemove(..) before 1.21.5 (no such BlockEntity hook there).
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        if (level instanceof ServerLevel serverLevel) {
            BusRegistry.SERVER.touch(serverLevel.dimension().identifier().toString(), pos);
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
        output.putLong(KEY_BUS, busId);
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
        busId = input.getLongOr(KEY_BUS, 0L);
        long display = input.getLongOr(KEY_DISPLAY_OF, 0L);
        clientDisplayOf = display == 0L ? null : BlockPos.of(display);
    }

    @Override
    //? if >=26.4 {
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
    //?} else {
    /*public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    *///?}
        CompoundTag tag = new CompoundTag();
        if (displayOf != null) {
            tag.putLong(KEY_DISPLAY_OF, displayOf.asLong());
        }
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public String toString() {
        return NeroArcadeCommon.MOD_ID + ":holo_projector@" + worldPosition.toShortString();
    }
}
