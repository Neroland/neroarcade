package za.co.neroland.neroarcade.cabinet;

import java.util.List;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.arena.ArenaFootprint;
import za.co.neroland.neroarcade.arena.WalkInput;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.bus.BusRegistry;
import za.co.neroland.neroarcade.bus.BusTopology;
import za.co.neroland.neroarcade.bus.HoloProjectorBlockEntity;
import za.co.neroland.neroarcade.compat.PlayerMessages;
import za.co.neroland.neroarcade.compat.Seams;
import za.co.neroland.neroarcade.compat.economy.CoinOp;
import za.co.neroland.neroarcade.config.NeroArcadeConfig;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.module.ModuleDefaults;
import za.co.neroland.neroarcade.module.ModuleType;
import za.co.neroland.neroarcade.progression.ArcadeMatchEnds;
import za.co.neroland.neroarcade.progression.ArcadeMilestones;
import za.co.neroland.neroarcade.registry.ModBlockEntities;
import za.co.neroland.neroarcade.registry.ModSounds;
import za.co.neroland.neroarcade.runtime.ArcadeRuntime;
import za.co.neroland.neroarcade.runtime.MatchState;
import za.co.neroland.neroarcade.runtime.SeatInput;

/**
 * The Arena Pad: a seat of the bus host's match for a player who walks. It never hosts and holds nothing. Each server
 * tick it reads where its player stands on the Holo-Projector's arena and latches the matching buttons
 * ({@link WalkInput}) in the host's match, in process; input packets addressed here are ignored. Runtime only: the
 * seat, like every other, is never saved. Persisted: the bus id cache.
 */
public class ArenaPadBlockEntity extends BlockEntity implements SeatHolder, BusSeatNode {

    /** Ticks off the arena and off the pad before the seat is released. */
    static final int OUTSIDE_TICKS = 60;
    /** How far past the arena's edge a walker still counts as playing. */
    static final double EDGE = 1.0;
    /** How close to the pad a player waits without losing the seat. */
    static final double PAD_REACH = 2.5;

    private static final String KEY_BUS = "bus";

    private long busId;
    private BusRole role = BusRole.SOLO;
    private int busSeatIndex = -1;
    private @Nullable BlockPos hostPos;
    private @Nullable Seat seat;
    private int outside;
    /** The pad was refused or left: it asks nobody again until it has been empty once. */
    private boolean needsClear;
    private boolean firstTick = true;

    public ArenaPadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARENA_PAD.get(), pos, state);
    }

    /** Common init: the {@code first_arena_match} record, for everyone who finished a credited match on a pad. */
    public static void init() {
        ArcadeMatchEnds.addHook((serverLevel, end) -> {
            if (end.hotSeat() || !serverLevel.isLoaded(end.hostPos())
                    || !(serverLevel.getBlockEntity(end.hostPos()) instanceof ArcadeCabinetBlockEntity host)
                    || host.matchHost() == null) {
                return;
            }
            for (Seat played : host.matchHost().seats()) {
                if (played != null && serverLevel.isLoaded(played.at)
                        && serverLevel.getBlockEntity(played.at) instanceof ArenaPadBlockEntity
                        && end.result().seats().stream()
                                .anyMatch(s -> !s.dropped() && s.uuid().equals(played.playerUuid))) {
                    ArcadeMilestones.firstArenaMatch(serverLevel.getServer(), played.playerUuid);
                }
            }
        });
    }

    // --- SeatHolder -------------------------------------------------------------------------------

    @Override
    public @Nullable MatchHost matchHost() {
        ArcadeCabinetBlockEntity host = hostCabinet();
        return host == null ? null : host.matchHost();
    }

    @Override
    public @Nullable Seat heldSeat() {
        return seat;
    }

    @Override
    public boolean acceptsInputPackets() {
        return false;
    }

    @Override
    public void countRejectedInput() {
        // input packets never reach a pad
    }

    @Override
    public void dropSeat(DropReason why) {
        Seat leaving = seat;
        if (leaving == null) {
            return;
        }
        seat = null;
        outside = 0;
        needsClear = true;
        MatchHost match = matchHost();
        if (match != null) {
            match.unbind(leaving.seat, why);
        }
        if (level instanceof ServerLevel serverLevel) {
            SeatRegistry.SERVER.release(leaving.playerUuid, seatKey(serverLevel));
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(leaving.playerUuid);
            if (player != null && match == null) {
                za.co.neroland.neroarcade.platform.Services.NETWORK.sendToPlayer(player,
                        za.co.neroland.neroarcade.network.MatchPhasePayload.released(
                                hostPos != null ? hostPos : worldPosition));
            }
            if (player != null && why != DropReason.ESC) {
                PlayerMessages.overlay(player, Component.translatable(why.langKey()));
            }
        }
    }

    // --- BusSeatNode ------------------------------------------------------------------------------

    @Override
    public BlockPos seatPos() {
        return getBlockPos();
    }

    @Override
    public boolean hasCartridge() {
        return false;
    }

    @Override
    public @Nullable ResolvedGame game() {
        return null;
    }

    @Override
    public long insertedAt() {
        return Long.MAX_VALUE;
    }

    @Override
    public boolean ownMatchRunning() {
        return false;
    }

    @Override
    public BusRole role() {
        return role;
    }

    @Override
    public long busId() {
        return busId;
    }

    @Override
    public void assignBus(long newBusId, BusRole newRole, int index, @Nullable BlockPos newHost, int cabinets,
            int present, List<BlockPos> screens) {
        BlockPos next = newRole == BusRole.NODE && newHost != null ? newHost.immutable() : null;
        if (busId == newBusId && role == newRole && busSeatIndex == index && Objects.equals(hostPos, next)) {
            return;
        }
        if (seat != null && !Objects.equals(hostPos, next)) {
            dropSeat(DropReason.HOST_GONE);
        }
        busId = newBusId;
        role = newRole;
        busSeatIndex = index;
        hostPos = next;
        setChanged();
    }

    @Override
    public void leaveBus(long fromBus) {
        if (busId != fromBus || fromBus == 0) {
            return;
        }
        dropSeat(DropReason.HOST_GONE);
        busId = 0;
        role = BusRole.SOLO;
        busSeatIndex = -1;
        hostPos = null;
        setChanged();
    }

    // --- seat -------------------------------------------------------------------------------------

    private String dimension(ServerLevel serverLevel) {
        return serverLevel.dimension().identifier().toString();
    }

    private SeatRegistry.SeatKey seatKey(ServerLevel serverLevel) {
        return new SeatRegistry.SeatKey(dimension(serverLevel), worldPosition.asLong());
    }

    public @Nullable ArcadeCabinetBlockEntity hostCabinet() {
        BlockPos at = hostPos;
        if (at == null || level == null || !level.isLoaded(at)) {
            return null;
        }
        return level.getBlockEntity(at) instanceof ArcadeCabinetBlockEntity h && h.role() == BusRole.HOST ? h : null;
    }

    /** The arena of this pad's bus, or null without a Holo-Projector showing a game. */
    private @Nullable ArenaFootprint arena(ServerLevel serverLevel) {
        BusTopology bus = busId == 0 ? null : BusRegistry.SERVER.get(dimension(serverLevel), busId);
        if (bus == null) {
            return null;
        }
        for (BlockPos pos : bus.projectors()) {
            if (serverLevel.isLoaded(pos) && serverLevel.getBlockEntity(pos) instanceof HoloProjectorBlockEntity p) {
                return p.footprint();
            }
        }
        return null;
    }

    /** Seats {@code player}, or tells them in one line why not. */
    public void takeSeat(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel) || Seat.heldBy(seat, player.getUUID())) {
            return;
        }
        String refused = refusal(serverLevel, player);
        if (refused == null) {
            needsClear = false;
            outside = 0;
            PlayerMessages.overlay(player, Component.translatable("neroarcade.arena_pad.msg.seated"));
            return;
        }
        needsClear = true;
        PlayerMessages.overlay(player, Component.translatable(refused));
        serverLevel.playSound(null, worldPosition, ModSounds.CABINET_DENY.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** Takes the seat and returns null, or returns the reason as a lang key with nothing changed. */
    private @Nullable String refusal(ServerLevel serverLevel, ServerPlayer player) {
        if (busId == 0 || role == BusRole.SOLO) {
            return "neroarcade.arena_pad.msg.no_bus";
        }
        if (role == BusRole.FULL) {
            return "neroarcade.cabinet.msg.bus_full";
        }
        ArcadeCabinetBlockEntity host = hostCabinet();
        if (host == null || host.game() == null) {
            return "neroarcade.cabinet.msg.no_host";
        }
        if (arena(serverLevel) == null) {
            return "neroarcade.arena_pad.msg.no_projector";
        }
        if (HotSeat.is(host.game())) {
            return "neroarcade.cabinet.msg.hot_seat_host";
        }
        if (seat != null) {
            return "neroarcade.cabinet.msg.taken";
        }
        if (SeatRegistry.SERVER.isSeated(player.getUUID())) {
            return "neroarcade.arena_pad.msg.already_seated";
        }
        return switch (host.seatAt(serverLevel, player, busSeatIndex, true, seatKey(serverLevel), worldPosition,
                () -> CoinOp.chargeSeat(serverLevel.getServer(), player.getUUID(), worldPosition),
                taken -> seat = taken)) {
            case SEATED -> null;
            case UNPAID -> "neroarcade.cabinet.msg.coin_op";
            case QUEUED -> "neroarcade.arena_pad.msg.queued";
            case IN_PROGRESS -> "neroarcade.cabinet.msg.in_progress";
            case RESERVED -> "neroarcade.cabinet.msg.reserved";
            case NOT_READY, NO_HOST -> "neroarcade.cabinet.msg.no_host";
            default -> "neroarcade.cabinet.msg.taken";
        };
    }

    /** Stepping on never spends money: with coin-op on, the pad waits for a use. */
    private static boolean freeToPlay() {
        return !NeroArcadeConfig.ECONOMY_COIN_OP.get() || NeroArcadeConfig.ECONOMY_COIN_OP_PRICE.get() <= 0
                || !Seams.coinOpBridged();
    }

    // --- tick -------------------------------------------------------------------------------------

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long time = serverLevel.getGameTime();
        if (firstTick) {
            firstTick = false;
            BusRegistry.SERVER.markDirty(dimension(serverLevel), busId);
            BusRegistry.SERVER.touch(dimension(serverLevel), worldPosition);
        }
        if (time % 20 == 0 && busId != 0 && BusRegistry.SERVER.get(dimension(serverLevel), busId) == null) {
            leaveBus(busId);
        }
        if (seat != null) {
            walk(serverLevel, seat);
        } else if (time % 4 == 0) {
            watchPlate(serverLevel);
        }
        if (time % 4 == 0) {
            mirrorBlockState(serverLevel);
        }
    }

    /** Someone stepped on a free pad: they take its seat. */
    private void watchPlate(ServerLevel serverLevel) {
        ServerPlayer standing = null;
        for (ServerPlayer player : serverLevel.players()) {
            if (!player.isSpectator() && player.onGround() && player.blockPosition().equals(worldPosition)) {
                standing = player;
                break;
            }
        }
        if (standing == null) {
            needsClear = false;
        } else if (!needsClear && busId != 0 && freeToPlay()) {
            takeSeat(standing);
        }
    }

    /** One tick of walking: the seat's buttons follow the player, or the seat is released. */
    private void walk(ServerLevel serverLevel, Seat current) {
        MatchHost match = matchHost();
        if (match == null) {
            dropSeat(DropReason.HOST_GONE);
            return;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(current.playerUuid);
        if (player == null) {
            dropSeat(DropReason.LOGOUT);
            return;
        }
        if (player.level() != serverLevel || player.isSpectator()) {
            dropSeat(DropReason.RANGE);
            return;
        }
        ArenaFootprint arena = arena(serverLevel);
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        boolean onArena = arena != null && arena.contains(x, y, z, EDGE);
        boolean atPad = player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5)
                <= PAD_REACH * PAD_REACH;
        outside = onArena || atPad ? 0 : outside + 1;
        if (outside >= OUTSIDE_TICKS) {
            dropSeat(DropReason.RANGE);
            return;
        }
        match.input(current.seat, input(match, current.seat, player, onArena ? arena : null));
    }

    private static SeatInput input(MatchHost match, int busSeat, ServerPlayer player, @Nullable ArenaFootprint arena) {
        boolean jump = jumping(player);
        if (!match.phase().running()) {
            return WalkInput.lobby(jump);
        }
        boolean sneak = player.isShiftKeyDown();
        ArcadeRuntime runtime = match.runtime();
        int runtimeSeat = match.runtimeSeatOf(busSeat);
        if (runtime == null || runtimeSeat < 0 || arena == null) {
            return WalkInput.standing(jump, sneak);
        }
        MatchState state = runtime.state();
        int pawn = state.pawnId(runtimeSeat);
        // Named in full: on Forge a block entity inherits a nested type called Entities, which hides an import.
        if (pawn == za.co.neroland.neroarcade.runtime.Entities.NONE || !state.exists(pawn)) {
            return WalkInput.standing(jump, sneak);
        }
        int pawnX = state.get(pawn, za.co.neroland.neroarcade.runtime.Entities.X);
        int pawnY = state.get(pawn, za.co.neroland.neroarcade.runtime.Entities.Y);
        return WalkInput.towards(player.getX() - arena.minX(), player.getZ() - arena.minZ(),
                pawnX, pawnY, bothAxes(match.game()), jump, sneak, player.getYRot());
    }

    /** Whether the game's controls read two directions at once (everything but plain four-way). */
    static boolean bothAxes(ResolvedGame game) {
        return !game.control().id().equals(ModuleDefaults.CONTROL)
                || game.props(ModuleType.CONTROL, 0).getBool("diagonals");
    }

    /** The jump key where the server knows it, else a player on the way up. */
    private static boolean jumping(ServerPlayer player) {
        //? if >=1.21.2 {
        return player.getLastClientInput().jump();
        //?} else {
        /*return !player.onGround() && player.getY() > player.yo;
        *///?}
    }

    private void mirrorBlockState(ServerLevel serverLevel) {
        BlockState state = getBlockState();
        if (!state.hasProperty(ArcadeBlockProperties.LINKED)) {
            return;
        }
        BlockState wanted = state.setValue(ArcadeBlockProperties.LINKED, hostPos != null)
                .setValue(ArcadeBlockProperties.ACTIVE, seat != null);
        if (wanted != state) {
            serverLevel.setBlock(worldPosition, wanted, Block.UPDATE_CLIENTS);
        }
    }

    // --- removal and saving -----------------------------------------------------------------------

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
    //?} else {
    /*// Called from the block's onRemove(..) before 1.21.5 (no such BlockEntity hook there).
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    *///?}
        dropSeat(DropReason.BROKEN);
        if (level instanceof ServerLevel serverLevel) {
            BusRegistry.SERVER.touch(dimension(serverLevel), pos);
        }
    }

    /** Removal or unload: memory only, no world access. */
    @Override
    public void setRemoved() {
        Seat leaving = seat;
        if (leaving != null && level instanceof ServerLevel serverLevel) {
            seat = null;
            SeatRegistry.SERVER.release(leaving.playerUuid, seatKey(serverLevel));
        }
        super.setRemoved();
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
    }

    @Override
    public String toString() {
        return NeroArcadeCommon.MOD_ID + ":arena_pad@" + worldPosition.toShortString();
    }
}
