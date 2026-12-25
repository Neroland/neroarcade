package za.co.neroland.neroarcade.arena;

import za.co.neroland.neroarcade.runtime.SeatInput;

/**
 * Turns a walker on the arena into the same buttons a cabinet seat sends: the pawn is steered towards the cell the
 * player stands on. The simulation never sees the player, only these ordinary input bits, so replays and scores work
 * unchanged. Pure.
 */
public final class WalkInput {

    /** Fixed-point units per cell, as in the runtime. */
    private static final int CELL = 256;
    /** Half a cell: closer than this on an axis, the pawn is where the player stands and nothing is pressed. */
    static final int DEAD_ZONE = CELL / 2;

    private WalkInput() {
    }

    /**
     * @param x         player position inside the footprint, in cells from the west edge
     * @param z         player position inside the footprint, in cells from the north edge
     * @param pawnX     pawn position, fixed point
     * @param pawnY     pawn position, fixed point
     * @param bothAxes  the game's controls read both axes at once; otherwise only the longer way is pressed
     * @param jump      A
     * @param sneak     B
     * @param yaw       where the player looks, in degrees (the aim of a twin-stick game)
     */
    public static SeatInput towards(double x, double z, int pawnX, int pawnY, boolean bothAxes, boolean jump,
            boolean sneak, float yaw) {
        int dx = (int) Math.floor(x * CELL) - pawnX;
        int dy = (int) Math.floor(z * CELL) - pawnY;
        boolean horizontal = Math.abs(dx) > DEAD_ZONE;
        boolean vertical = Math.abs(dy) > DEAD_ZONE;
        if (horizontal && vertical && !bothAxes) {
            if (Math.abs(dx) >= Math.abs(dy)) {
                vertical = false;
            } else {
                horizontal = false;
            }
        }
        int buttons = buttons(jump, sneak);
        if (horizontal) {
            buttons |= dx > 0 ? SeatInput.RIGHT : SeatInput.LEFT;
        }
        if (vertical) {
            buttons |= dy > 0 ? SeatInput.DOWN : SeatInput.UP;
        }
        double radians = Math.toRadians(yaw);
        return SeatInput.of(buttons, (int) Math.round(-Math.sin(radians) * 127), (int) Math.round(Math.cos(radians) * 127));
    }

    /** Standing on the pad or outside the arena: the pawn is not steered, A and B still work. */
    public static SeatInput standing(boolean jump, boolean sneak) {
        return SeatInput.of(buttons(jump, sneak), 0, 0);
    }

    /** Between matches a jump is START (ready, or a rematch) and nothing else is pressed. */
    public static SeatInput lobby(boolean jump) {
        return SeatInput.of(jump ? SeatInput.START : 0, 0, 0);
    }

    private static int buttons(boolean jump, boolean sneak) {
        return (jump ? SeatInput.A : 0) | (sneak ? SeatInput.B : 0);
    }
}
