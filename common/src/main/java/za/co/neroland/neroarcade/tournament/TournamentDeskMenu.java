package za.co.neroland.neroarcade.tournament;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.compat.economy.CoinOp;
import za.co.neroland.neroarcade.registry.ModItems;
import za.co.neroland.neroarcade.registry.ModMenus;

/**
 * The Tournament Desk's menu: slot 0 the game, slots 1 to 9 the prizes (three for each place), then the player
 * inventory. Every button is a {@code clickMenuButton}; what the screen shows arrives as numbers in data slots, built
 * for the one viewer. No entrant's name or id is ever sent.
 */
public class TournamentDeskMenu extends AbstractContainerMenu {

    public static final int BUTTON_OPEN = 0;
    public static final int BUTTON_JOIN = 1;
    public static final int BUTTON_START = 2;
    public static final int BUTTON_CANCEL = 3;
    public static final int BUTTON_POT_LESS = 4;
    public static final int BUTTON_POT_MORE = 5;

    public static final int WIDTH = 248;
    public static final int HEIGHT = 230;
    public static final int CARTRIDGE_X = 12;
    public static final int CARTRIDGE_Y = 29;
    public static final int PRIZE_X = 36;
    public static final int PRIZE_Y = 51;
    public static final int INVENTORY_X = 44;
    public static final int INVENTORY_Y = 148;

    static final int BOARD_CELLS = Tournament.MAX_ENTRANTS * 2;

    // data slots: each is one signed 16-bit value on the wire
    private static final int PHASE = 0;
    private static final int FORMAT = 1;
    private static final int MINE = 2;
    private static final int COUNT = 3;
    private static final int FIRST = 4;
    private static final int SECOND = 5;
    private static final int SECONDS = 6;
    private static final int STATUS = 7;
    private static final int POT = 8;
    private static final int CHAMPION = 10;
    private static final int FLAGS = 11;
    private static final int MINIMUM = 12;
    private static final int BOARD_LENGTH = 13;
    private static final int BOARD = 14;
    static final int DATA_COUNT = BOARD + BOARD_CELLS * 2;

    private static final int FLAG_MANAGES = 1;
    private static final int FLAG_LOCKED = 2;
    private static final int FLAG_POT = 4;

    private final ContainerData data;
    private final @Nullable TournamentDeskBlockEntity desk;

    /** Client-side reconstruction (the {@code MenuType} factory). */
    public TournamentDeskMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(TournamentDeskBlockEntity.SIZE),
                new SimpleContainerData(DATA_COUNT), null);
    }

    /** Server side, bound to a desk. */
    public TournamentDeskMenu(int containerId, Inventory playerInventory, TournamentDeskBlockEntity desk) {
        this(containerId, playerInventory, desk.inventory(), new DeskData(desk, playerInventory.player), desk);
    }

    private TournamentDeskMenu(int containerId, Inventory playerInventory, Container container, ContainerData data,
            @Nullable TournamentDeskBlockEntity desk) {
        super(ModMenus.TOURNAMENT_DESK.get(), containerId);
        checkContainerSize(container, TournamentDeskBlockEntity.SIZE);
        checkContainerDataCount(data, DATA_COUNT);
        this.data = data;
        this.desk = desk;
        addSlot(new DeskSlot(container, TournamentDeskBlockEntity.SLOT_CARTRIDGE, CARTRIDGE_X, CARTRIDGE_Y));
        for (int place = 0; place < 3; place++) {
            for (int i = 0; i < TournamentDeskBlockEntity.PRIZES_PER_PLACE; i++) {
                addSlot(new DeskSlot(container,
                        TournamentDeskBlockEntity.FIRST_PRIZE + place * TournamentDeskBlockEntity.PRIZES_PER_PLACE + i,
                        PRIZE_X + i * 18, PRIZE_Y + place * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                //? if >=26.4 {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18,
                        Slot.Section.INVENTORY));
                //?} else {
                /*addSlot(new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
                *///?}
            }
        }
        for (int col = 0; col < 9; col++) {
            //? if >=26.4 {
            addSlot(new Slot(playerInventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58, Slot.Section.HOTBAR));
            //?} else {
            /*addSlot(new Slot(playerInventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
            *///?}
        }
        addDataSlots(data);
    }

    // --- what the screen reads --------------------------------------------------------------------

    /** The bracket, or null while no tournament is on. */
    public @Nullable BracketView view() {
        int phase = data.get(PHASE) - 1;
        int format = data.get(FORMAT);
        if (phase < 0 || phase >= Tournament.Phase.values().length || format < 0
                || format >= Tournament.Format.values().length) {
            return null;
        }
        int[] board = new int[Math.max(0, Math.min(BOARD_CELLS, data.get(BOARD_LENGTH)))];
        for (int i = 0; i < board.length; i++) {
            board[i] = wide(BOARD + i * 2);
        }
        return new BracketView(Tournament.Phase.values()[phase], Tournament.Format.values()[format], data.get(COUNT),
                data.get(FIRST), data.get(SECOND), data.get(SECONDS), data.get(CHAMPION), board);
    }

    private int wide(int index) {
        return join(data.get(index), data.get(index + 1));
    }

    static int low(int value) {
        return (short) value;
    }

    static int high(int value) {
        return value >> 16;
    }

    static int join(int low, int high) {
        return high << 16 | low & 0xFFFF;
    }

    /** The viewer's own entrant number, 0 when not signed up. */
    public int mine() {
        return data.get(MINE);
    }

    public int minimum() {
        return data.get(MINIMUM);
    }

    public DeskStatus status() {
        return DeskStatus.of(data.get(STATUS));
    }

    public int pot() {
        return wide(POT);
    }

    public boolean potAllowed() {
        return (data.get(FLAGS) & FLAG_POT) != 0;
    }

    /** The viewer opened this tournament or is an operator. */
    public boolean manages() {
        return (data.get(FLAGS) & FLAG_MANAGES) != 0;
    }

    public boolean locked() {
        return (data.get(FLAGS) & FLAG_LOCKED) != 0;
    }

    public boolean hasCartridge() {
        return slots.get(TournamentDeskBlockEntity.SLOT_CARTRIDGE).hasItem();
    }

    // --- actions ----------------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (desk == null || !(player instanceof ServerPlayer server)) {
            return false;
        }
        switch (id) {
            case BUTTON_OPEN -> desk.open(server);
            case BUTTON_JOIN -> desk.joinOrLeave(server);
            case BUTTON_START -> desk.startNow(server);
            case BUTTON_CANCEL -> desk.cancel(server);
            case BUTTON_POT_LESS -> desk.changePot(-1);
            case BUTTON_POT_MORE -> desk.changePot(1);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return desk == null || Container.stillValidBlockEntity(desk, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        int size = TournamentDeskBlockEntity.SIZE;
        boolean moved;
        if (index < size) {
            moved = moveItemStackTo(stack, size, slots.size(), true);
        } else if (!hasCartridge() && slots.get(TournamentDeskBlockEntity.SLOT_CARTRIDGE).mayPlace(stack)) {
            moved = moveItemStackTo(stack, 0, TournamentDeskBlockEntity.FIRST_PRIZE, false);
        } else {
            moved = !locked() && moveItemStackTo(stack, TournamentDeskBlockEntity.FIRST_PRIZE, size, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    /** The game or a prize; fixed while a tournament is on. */
    private final class DeskSlot extends Slot {
        private final boolean cartridge;

        DeskSlot(Container container, int index, int x, int y) {
            //? if >=26.4 {
            super(container, index, x, y, Slot.Section.INPUT);
            //?} else {
            /*super(container, index, x, y);
            *///?}
            this.cartridge = index == TournamentDeskBlockEntity.SLOT_CARTRIDGE;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !locked() && (!cartridge || stack.is(ModItems.CARTRIDGE.get()));
        }

        @Override
        public boolean mayPickup(Player player) {
            return !locked();
        }

        @Override
        public int getMaxStackSize() {
            return cartridge ? 1 : 64;
        }
    }

    /** The desk as one viewer's numbers. The view is built once per tick, not once per slot. */
    private static final class DeskData implements ContainerData {
        private final TournamentDeskBlockEntity desk;
        private final Player viewer;
        private @Nullable BracketView view;
        private long builtAt = Long.MIN_VALUE;

        DeskData(TournamentDeskBlockEntity desk, Player viewer) {
            this.desk = desk;
            this.viewer = viewer;
        }

        private @Nullable BracketView view() {
            long now = desk.getLevel() == null ? 0 : desk.getLevel().getGameTime();
            if (now != builtAt || (view != null) != desk.busy()) {
                builtAt = now;
                view = desk.view();
            }
            return view;
        }

        @Override
        public int get(int index) {
            BracketView now = view();
            Tournament tournament = desk.tournament();
            return switch (index) {
                case PHASE -> now == null ? 0 : now.phase().ordinal() + 1;
                case FORMAT -> now == null ? 0 : now.format().ordinal();
                case MINE -> tournament == null ? 0 : Math.max(0, tournament.numberOf(viewer.getUUID()));
                case COUNT -> now == null ? 0 : now.entrants();
                case FIRST -> now == null ? 0 : now.first();
                case SECOND -> now == null ? 0 : now.second();
                case SECONDS -> now == null ? 0 : now.secondsLeft();
                case STATUS -> desk.status().ordinal();
                case POT -> low(desk.pot());
                case POT + 1 -> high(desk.pot());
                case CHAMPION -> now == null ? 0 : now.champion();
                case FLAGS -> (desk.manages(viewer) ? FLAG_MANAGES : 0) | (desk.locked() ? FLAG_LOCKED : 0)
                        | (CoinOp.potLimit() > 0 ? FLAG_POT : 0);
                case MINIMUM -> tournament == null ? 0 : tournament.minimum();
                case BOARD_LENGTH -> now == null ? 0 : Math.min(BOARD_CELLS, now.board().length);
                default -> cell(now, index - BOARD);
            };
        }

        private static int cell(@Nullable BracketView now, int half) {
            if (now == null || half < 0 || half / 2 >= now.board().length) {
                return 0;
            }
            int value = now.board()[half / 2];
            return (half & 1) == 0 ? low(value) : high(value);
        }

        @Override
        public void set(int index, int value) {
            // read-only: the desk decides
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
