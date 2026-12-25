package za.co.neroland.neroarcade.tournament;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.bus.BusRegistry;
import za.co.neroland.neroarcade.bus.BusTopology;
import za.co.neroland.neroarcade.cabinet.ArcadeCabinetBlockEntity;
import za.co.neroland.neroarcade.cabinet.BusPhase;
import za.co.neroland.neroarcade.cabinet.DropReason;
import za.co.neroland.neroarcade.cabinet.MatchHost;
import za.co.neroland.neroarcade.cabinet.MatchListener;
import za.co.neroland.neroarcade.cabinet.Seat;
import za.co.neroland.neroarcade.cabinet.SeatHolder;
import za.co.neroland.neroarcade.compat.PlayerMessages;
import za.co.neroland.neroarcade.compat.economy.CoinOp;
import za.co.neroland.neroarcade.config.NeroArcadeConfig;
import za.co.neroland.neroarcade.exchange.Exchange;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.game.ValidationError;
import za.co.neroland.neroarcade.item.CartridgeItem;
import za.co.neroland.neroarcade.item.CupEngraving;
import za.co.neroland.neroarcade.item.ItemGiving;
import za.co.neroland.neroarcade.item.StoredCartridge;
import za.co.neroland.neroarcade.privacy.CreditOptIn;
import za.co.neroland.neroarcade.progression.ArcadeMilestones;
import za.co.neroland.neroarcade.registry.ModBlockEntities;
import za.co.neroland.neroarcade.registry.ModDataComponents;
import za.co.neroland.neroarcade.registry.ModItems;
import za.co.neroland.neroarcade.registry.ModStats;

/**
 * The Tournament Desk: slot 0 holds the cartridge to play, slots 1-9 the prizes (a row of three each for first, second
 * and third place). It runs one {@link Tournament} for the bus it is cabled to: it lends its cartridge to an empty
 * cabinet, keeps seats free for the players who are up, reads the results off the match-end path and hands out the
 * prizes and the cups. The entrants, the organiser and the pot live in memory only, so a restart cancels a running
 * tournament and everything in the slots is still there.
 */
public class TournamentDeskBlockEntity extends BlockEntity implements MenuProvider, TournamentDesks.EntrantHolder {

    public static final int SLOT_CARTRIDGE = 0;
    public static final int FIRST_PRIZE = 1;
    public static final int PRIZES_PER_PLACE = 3;
    public static final int SIZE = 10;

    /** How long the final placing stays up. */
    private static final int DONE_TICKS = 400;
    /** How long a running tournament waits for its cabinets to come back. */
    private static final int HOST_WAIT_TICKS = 600;

    private static final String KEY_BUS = "bus";
    private static final String KEY_LENT_POS = "lent_pos";
    private static final String KEY_LENT_ID = "lent_id";
    private static final String KEY_VIEW = "view";
    private static final String KEY_EXHIBIT = "exhibit";

    private static final Codec<List<Integer>> INTS = Codec.INT.listOf();

    private final SimpleContainer inventory = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            TournamentDeskBlockEntity.this.setChanged();
        }
    };

    private long busId;
    private @Nullable BlockPos hostPos;

    // the running tournament: memory only
    private @Nullable Tournament tournament;
    private @Nullable UUID organiser;
    private int pot;
    private String gameId = "";
    private String gameTitle = "";
    private long doneAt;
    private int hostMissing;
    private boolean counting;
    private List<UUID> announced = List.of();
    private DeskStatus status = DeskStatus.NONE;

    // a lent cartridge is remembered across a restart, so it always finds its way back
    private String lentId = "";
    private @Nullable BlockPos lentTo;

    private boolean exhibit;
    private int[] shown = new int[0];

    public TournamentDeskBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TOURNAMENT_DESK.get(), pos, state);
    }

    // --- what others ask --------------------------------------------------------------------------

    public SimpleContainer inventory() {
        return inventory;
    }

    public @Nullable Tournament tournament() {
        return tournament;
    }

    /** The title of the game being played for, or an empty string. */
    public String gameTitle() {
        return gameTitle;
    }

    public DeskStatus status() {
        return status;
    }

    public int pot() {
        return pot;
    }

    /** A tournament holds the bus: sign-up, matches or the final placing. */
    public boolean busy() {
        return tournament != null;
    }

    /** The slots are fixed while a tournament is on or the cartridge is out on loan. */
    public boolean locked() {
        return busy() || lentTo != null || exhibit;
    }

    public boolean mayPlay(UUID player) {
        return tournament == null || tournament.mayPlay(player);
    }

    public boolean manages(Player player) {
        return player instanceof ServerPlayer server && (server.getUUID().equals(organiser) || Exchange.isOp(server));
    }

    /** What screens show, on both sides; null with no tournament. */
    public @Nullable BracketView view() {
        if (tournament != null && level != null) {
            return tournament.view(level.getGameTime());
        }
        return BracketView.unpack(shown);
    }

    @Override
    public boolean holds(UUID player) {
        return player.equals(organiser) || tournament != null && tournament.numberOf(player) > 0;
    }

    @Override
    public boolean forget(UUID player) {
        boolean held = holds(player);
        if (player.equals(organiser)) {
            organiser = null;
            pot = 0;
        }
        if (tournament != null) {
            tournament.leave(player);
        }
        if (announced.contains(player)) {
            announced = List.of();
        }
        return held;
    }

    // --- the bus ----------------------------------------------------------------------------------

    public void assignBus(long newBusId, @Nullable BlockPos newHost) {
        if (busId != newBusId || !Objects.equals(hostPos, newHost)) {
            busId = newBusId;
            hostPos = newHost == null ? null : newHost.immutable();
            setChanged();
        }
    }

    public void leaveBus(long fromBus) {
        if (busId == fromBus && fromBus != 0) {
            busId = 0;
            hostPos = null;
            setChanged();
        }
    }

    private @Nullable BusTopology bus(ServerLevel serverLevel) {
        return busId == 0 ? null
                : BusRegistry.SERVER.get(serverLevel.dimension().identifier().toString(), busId);
    }

    private @Nullable ArcadeCabinetBlockEntity host(ServerLevel serverLevel) {
        return hostPos != null && serverLevel.isLoaded(hostPos)
                && serverLevel.getBlockEntity(hostPos) instanceof ArcadeCabinetBlockEntity cabinet
                && cabinet.hasCartridge() ? cabinet : null;
    }

    // --- buttons ----------------------------------------------------------------------------------

    /** Opens sign-up, or says why not. */
    void open(ServerPlayer player) {
        if (level instanceof ServerLevel serverLevel && !locked()) {
            status = tryOpen(serverLevel, player);
            setChanged();
        }
    }

    private DeskStatus tryOpen(ServerLevel serverLevel, ServerPlayer player) {
        if (!NeroArcadeConfig.TOURNAMENTS_ENABLED.get()) {
            return DeskStatus.DISABLED;
        }
        BusTopology bus = bus(serverLevel);
        if (bus == null) {
            return DeskStatus.NO_BUS;
        }
        StoredCartridge stored = CartridgeItem.storedOf(inventory.getItem(SLOT_CARTRIDGE));
        if (stored == null) {
            return DeskStatus.NO_CARTRIDGE;
        }
        ResolvedGame game;
        try {
            game = stored.resolve();
        } catch (ValidationError unreadable) {
            return DeskStatus.UNREADABLE;
        }
        Optional<Tournament.Format> format = DeskRules.formatOf(game);
        if (format.isEmpty()) {
            return DeskStatus.WRONG_SEATS;
        }
        if (format.get() == Tournament.Format.KNOCKOUT && bus.cabinets().size() < 2) {
            return DeskStatus.NEED_SEATS;
        }
        if (!CoinOp.canFund(serverLevel.getServer(), player.getUUID(), pot)) {
            return DeskStatus.POT_UNFUNDED;
        }
        ArcadeCabinetBlockEntity host = host(serverLevel);
        if (host != null) {
            ResolvedGame loaded = host.game();
            if (loaded == null || !loaded.def().id().equals(game.def().id())) {
                return DeskStatus.OTHER_GAME;
            }
        } else if (!lend(serverLevel, bus, game.def().id())) {
            return DeskStatus.NO_CABINET;
        }
        tournament = new Tournament(format.get(), serverLevel.getGameTime());
        organiser = player.getUUID();
        gameId = game.def().id();
        gameTitle = game.def().title();
        hostMissing = 0;
        counting = false;
        announced = List.of();
        return DeskStatus.NONE;
    }

    /** Puts the desk's cartridge into the first empty cabinet on the bus. */
    private boolean lend(ServerLevel serverLevel, BusTopology bus, String id) {
        for (BlockPos pos : bus.cabinets()) {
            if (serverLevel.isLoaded(pos) && serverLevel.getBlockEntity(pos) instanceof ArcadeCabinetBlockEntity cabinet
                    && !cabinet.hasCartridge() && cabinet.showcaseInsert(inventory.getItem(SLOT_CARTRIDGE).copy())) {
                inventory.setItem(SLOT_CARTRIDGE, ItemStack.EMPTY);
                lentTo = pos.immutable();
                lentId = id;
                return true;
            }
        }
        return false;
    }

    void joinOrLeave(ServerPlayer player) {
        if (tournament == null) {
            return;
        }
        if (!tournament.leave(player.getUUID()) && !tournament.join(player.getUUID())
                && tournament.phase() == Tournament.Phase.SIGN_UP) {
            status = DeskStatus.FULL;
        }
    }

    void startNow(ServerPlayer player) {
        if (tournament == null || tournament.phase() != Tournament.Phase.SIGN_UP || level == null) {
            return;
        }
        status = !manages(player) ? DeskStatus.NOT_ORGANISER
                : tournament.start(level.getGameTime()) ? DeskStatus.NONE : DeskStatus.TOO_FEW;
    }

    void cancel(ServerPlayer player) {
        if (tournament == null || tournament.phase() == Tournament.Phase.DONE) {
            return;
        }
        if (manages(player)) {
            close(DeskStatus.CANCELLED);
        } else {
            status = DeskStatus.NOT_ORGANISER;
        }
    }

    /** Raises or lowers the pot before sign-up opens. */
    void changePot(int direction) {
        if (tournament == null) {
            int limit = CoinOp.potLimit();
            int step = limit <= 20 ? 1 : limit <= 200 ? 10 : limit <= 2000 ? 100 : 1000;
            pot = Math.max(0, Math.min(limit, pot + Integer.signum(direction) * step));
        }
    }

    // --- tick -------------------------------------------------------------------------------------

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (now % 20 == 0 && busId != 0 && bus(serverLevel) == null) {
            leaveBus(busId);
        }
        if (tournament != null) {
            tickTournament(serverLevel, tournament, now);
        } else if (lentTo != null && now % 20 == 0) {
            reclaim(serverLevel);
        }
        if (now % 10 == 0) {
            show();
        }
    }

    private void tickTournament(ServerLevel serverLevel, Tournament t, long now) {
        if (t.phase() == Tournament.Phase.DONE) {
            if (doneAt == 0) {
                doneAt = now;
                payOut(serverLevel, t);
            } else if (now - doneAt >= DONE_TICKS) {
                close(DeskStatus.NONE);
            }
            return;
        }
        ArcadeCabinetBlockEntity cabinet = host(serverLevel);
        ResolvedGame game = cabinet == null ? null : cabinet.game();
        if (game == null || !game.def().id().equals(gameId)) {
            if (++hostMissing > HOST_WAIT_TICKS) {
                close(DeskStatus.HOST_LOST);
            }
            return;
        }
        hostMissing = 0;
        if (t.phase() == Tournament.Phase.SIGN_UP) {
            if (t.ticksLeft(now) == 0 && !t.start(now)) {
                close(DeskStatus.TOO_FEW);
            }
            return;
        }
        if (t.overtime(now)) {
            close(DeskStatus.CANCELLED);
            return;
        }
        runMatch(serverLevel, t, cabinet.matchHost(), now);
        announce(serverLevel, t);
    }

    private void runMatch(ServerLevel serverLevel, Tournament t, @Nullable MatchHost match, long now) {
        List<UUID> called = t.called();
        Set<UUID> seated = new HashSet<>();
        boolean running = match != null && match.phase().running();
        if (match != null) {
            for (Seat seat : match.seats()) {
                if (seat != null && called.contains(seat.playerUuid)) {
                    seated.add(seat.playerUuid);
                } else if (seat != null && match.phase() != BusPhase.RESULTS && !running) {
                    drop(serverLevel, seat);
                }
            }
        }
        boolean all = !called.isEmpty() && seated.size() == called.size();
        if (match != null && match.phase() == BusPhase.LOBBY) {
            for (int i = 0; i < match.seatCount(); i++) {
                Seat seat = match.seat(i);
                // ready for the players once everyone is here, and hold an early START back until then
                if (seat != null && seat.ready() != all && match.phase() == BusPhase.LOBBY) {
                    match.pressStart(i);
                }
            }
        }
        if (match != null && match.phase() == BusPhase.PLAYING && all) {
            counting = true;
        } else if (counting && !running) {
            counting = false;
            t.abandoned(now);
        }
        t.tick(now, seated, running);
    }

    private static void drop(ServerLevel serverLevel, Seat seat) {
        if (seat.at != null && serverLevel.isLoaded(seat.at)
                && serverLevel.getBlockEntity(seat.at) instanceof SeatHolder holder) {
            holder.dropSeat(DropReason.TOURNAMENT);
        }
    }

    /** Tells the players who are up, once per call. */
    private void announce(ServerLevel serverLevel, Tournament t) {
        List<UUID> called = t.called();
        if (called.equals(announced)) {
            return;
        }
        for (UUID id : called) {
            if (!announced.contains(id)) {
                tell(serverLevel, id, Component.translatable("neroarcade.tournament.msg.called",
                        Tournament.CALL_TICKS / 20));
            }
        }
        announced = called;
    }

    /** From the match-end path: a finished match on this desk's bus. */
    void onMatchEnd(ServerLevel serverLevel, MatchListener.MatchEnd end) {
        if (tournament == null || end.hotSeat() || !end.result().cartridgeId().equals(gameId)) {
            return;
        }
        List<Tournament.Line> lines = new ArrayList<>();
        end.result().seats().forEach(s -> lines.add(new Tournament.Line(s.uuid(), s.score(), s.rank(), s.dropped())));
        if (tournament.result(lines, serverLevel.getGameTime())) {
            counting = false;
            announced = List.of();
        }
    }

    // --- the end ----------------------------------------------------------------------------------

    private void payOut(ServerLevel serverLevel, Tournament t) {
        List<UUID> podium = t.podium();
        if (podium.isEmpty()) {
            return;
        }
        ArcadeMilestones.tournamentFinished(gameId, t.count());
        List<ItemStack> cups = List.of(new ItemStack(ModItems.CHAMPIONS_CUP.get()),
                new ItemStack(ModItems.CHAMPIONS_CUP_SILVER.get()), new ItemStack(ModItems.CHAMPIONS_CUP_BRONZE.get()));
        for (int place = 0; place < podium.size(); place++) {
            UUID id = podium.get(place);
            ServerPlayer player = id == null ? null : serverLevel.getServer().getPlayerList().getPlayer(id);
            if (player == null) {
                continue; // their prizes stay in the desk
            }
            ItemStack cup = cups.get(place);
            ModDataComponents.writeCup(cup, new CupEngraving(
                    CreditOptIn.isOn(serverLevel.getServer(), id) ? player.getScoreboardName() : "", gameTitle));
            ItemGiving.give(player, cup);
            for (int i = 0; i < PRIZES_PER_PLACE; i++) {
                int slot = FIRST_PRIZE + place * PRIZES_PER_PLACE + i;
                ItemStack prize = inventory.getItem(slot);
                if (!prize.isEmpty()) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                    ItemGiving.give(player, prize);
                }
            }
            PlayerMessages.chat(player, Component.translatable("neroarcade.tournament.msg.place." + (place + 1)));
        }
        UUID champion = podium.get(0);
        if (champion != null) {
            ArcadeMilestones.tournamentWon(serverLevel.getServer(), champion);
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(champion);
            if (player != null) {
                player.awardStat(ModStats.TOURNAMENTS_WON.get());
            }
            if (pot > 0 && organiser != null && !organiser.equals(champion)) {
                boolean paid = CoinOp.payPot(serverLevel.getServer(), organiser, champion, pot);
                tell(serverLevel, champion, Component.translatable(
                        paid ? "neroarcade.tournament.msg.pot" : "neroarcade.tournament.msg.pot_failed", pot));
            }
        }
    }

    private static void tell(ServerLevel serverLevel, UUID id, Component message) {
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(id);
        if (player != null) {
            PlayerMessages.chat(player, message);
        }
    }

    private void close(DeskStatus why) {
        tournament = null;
        organiser = null;
        announced = List.of();
        doneAt = 0;
        pot = 0;
        status = why;
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            reclaim(serverLevel);
            show();
        }
    }

    /** Brings a lent cartridge home; waits for an unloaded cabinet and for a match somebody is still playing. */
    private void reclaim(ServerLevel serverLevel) {
        if (lentTo == null || !serverLevel.isLoaded(lentTo)) {
            return;
        }
        if (serverLevel.getBlockEntity(lentTo) instanceof ArcadeCabinetBlockEntity cabinet && cabinet.hasCartridge()) {
            MatchHost match = cabinet.matchHost();
            if (match != null && match.phase().running()) {
                return;
            }
            StoredCartridge stored = CartridgeItem.storedOf(cabinet.cartridge());
            if (stored != null && stored.rawId().equals(lentId)) {
                ItemStack back = cabinet.takeCartridge();
                if (inventory.getItem(SLOT_CARTRIDGE).isEmpty()) {
                    inventory.setItem(SLOT_CARTRIDGE, back);
                } else {
                    Containers.dropItemStack(serverLevel, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                            worldPosition.getZ() + 0.5, back);
                }
            }
        }
        lentTo = null; // home again, or somebody broke the cabinet and it dropped there
        lentId = "";
        setChanged();
    }

    // --- what clients see -------------------------------------------------------------------------

    /** Sends the bracket when it changed (never for the clock alone) and keeps {@code active} in step. */
    private void show() {
        if (!(level instanceof ServerLevel serverLevel) || isRemoved() || exhibit) {
            return;
        }
        int[] next = packed();
        BlockState state = getBlockState();
        BlockState wanted = state.setValue(ArcadeBlockProperties.ACTIVE, tournament != null);
        if (wanted != state) {
            serverLevel.setBlock(worldPosition, wanted, Block.UPDATE_CLIENTS);
        }
        if (!Arrays.equals(next, shown)) {
            shown = next;
            serverLevel.sendBlockUpdated(worldPosition, wanted, wanted, Block.UPDATE_CLIENTS);
        }
    }

    private int[] packed() {
        if (tournament == null) {
            return new int[0];
        }
        BracketView v = tournament.view(0);
        return new BracketView(v.phase(), v.format(), v.entrants(), v.first(), v.second(), 0, v.champion(), v.board())
                .pack();
    }

    /** For galleries and the demo world: shows a made-up bracket for good and runs nothing. */
    public void showcase(BracketView view) {
        exhibit = true;
        shown = view.pack();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    //? if >=26.4 {
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
    //?} else {
    /*public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
    *///?}
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(KEY_VIEW, shown);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- menu -------------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.neroarcade.tournament_desk");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TournamentDeskMenu(containerId, playerInventory, this);
    }

    // --- life -------------------------------------------------------------------------------------

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel) {
            TournamentDesks.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        TournamentDesks.remove(this);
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
            tournament = null;
            organiser = null;
            reclaim(serverLevel);
            Containers.dropContents(level, pos, inventory);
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
        //? if >=1.21.6 {
        ContainerHelper.saveAllItems(output, inventory.getItems());
        //?} else if >=1.20.5 {
        /*ContainerHelper.saveAllItems(tag, inventory.getItems(), registries);
        *///?} else {
        /*za.co.neroland.neroarcade.compat.LegacyInventory.save(tag, inventory);
        *///?}
        output.putLong(KEY_BUS, busId);
        if (lentTo != null) {
            output.putLong(KEY_LENT_POS, lentTo.asLong());
            output.putString(KEY_LENT_ID, lentId);
        }
        if (exhibit) {
            output.store(KEY_EXHIBIT, INTS, Arrays.stream(shown).boxed().toList());
        }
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
        inventory.clearContent();
        //? if >=1.21.6 {
        ContainerHelper.loadAllItems(input, inventory.getItems());
        //?} else if >=1.20.5 {
        /*ContainerHelper.loadAllItems(tag, inventory.getItems(), registries);
        *///?} else {
        /*za.co.neroland.neroarcade.compat.LegacyInventory.load(tag, inventory);
        *///?}
        busId = input.getLongOr(KEY_BUS, 0L);
        lentId = input.getStringOr(KEY_LENT_ID, "");
        lentTo = lentId.isEmpty() ? null : BlockPos.of(input.getLongOr(KEY_LENT_POS, 0L));
        int[] fixed = ints(input, KEY_EXHIBIT);
        exhibit = fixed.length > 0;
        shown = exhibit ? fixed : ints(input, KEY_VIEW);
    }

    private static int[] ints(ValueInput input, String key) {
        return input.read(key, INTS).orElse(List.of()).stream().mapToInt(Integer::intValue).toArray();
    }
}
