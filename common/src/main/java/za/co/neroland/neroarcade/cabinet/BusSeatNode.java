package za.co.neroland.neroarcade.cabinet;

import java.util.List;

import net.minecraft.core.BlockPos;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.game.ResolvedGame;

/** A block entity that takes one of a Link Bus's four seat places: the arcade cabinet and the Arena Pad. */
public interface BusSeatNode {

    BlockPos getBlockPos();

    /** Whether a cartridge sits here (a pad never holds one, so it never hosts). */
    boolean hasCartridge();

    /** The readable game here, or null. */
    @Nullable
    ResolvedGame game();

    /** When the cartridge went in (host election: first inserted wins). */
    long insertedAt();

    /** A match hosted here counts down or plays. */
    boolean ownMatchRunning();

    @Nullable
    Seat heldSeat();

    BusRole role();

    long busId();

    /** The hub's assignment after a discovery; see {@link ArcadeCabinetBlockEntity#assignBus}. */
    void assignBus(long newBusId, BusRole newRole, int index, @Nullable BlockPos hostPos, int cabinets, int present,
            List<BlockPos> screens);

    /** Off bus {@code fromBus}. */
    void leaveBus(long fromBus);
}
