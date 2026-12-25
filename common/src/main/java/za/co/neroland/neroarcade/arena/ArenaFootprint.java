package za.co.neroland.neroarcade.arena;

import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.runtime.Budgets;

/**
 * The floor a Holo-Projector draws a game on: one game cell per block, centred on the projector, north up. Pure
 * geometry, shared by the server (walking) and the client (drawing), so both always agree on where a cell is.
 *
 * @param minX   west edge (block coordinate of cell column 0)
 * @param floorY height of the floor surface: the top of the projector's block
 * @param minZ   north edge (block coordinate of cell row 0)
 * @param width  cells, west to east
 * @param height cells, north to south
 */
public record ArenaFootprint(int minX, int floorY, int minZ, int width, int height) {

    /** Clear air an arena needs above its floor for the standing holograms. */
    public static final int CLEAR_HEIGHT = 3;
    /** How far a walker's feet may be above or below the floor and still count as standing on it. */
    private static final double FLOOR_REACH = 2.5;

    /** The footprint of an arena of {@code width} x {@code height} cells around a projector at (x, y, z). */
    public static ArenaFootprint around(int x, int y, int z, int width, int height) {
        return new ArenaFootprint(x - width / 2, y + 1, z - height / 2, width, height);
    }

    /** The footprint of {@code game}, with the same size limits the runtime builds its board with. */
    public static ArenaFootprint of(ResolvedGame game, int x, int y, int z) {
        int side = Math.min(Budgets.maxArenaSide(), Budgets.HARD_MAX_ARENA_SIDE);
        return around(x, y, z, clamp(game.arenaWidth(), side), clamp(game.arenaHeight(), side));
    }

    private static int clamp(int cells, int side) {
        return Math.max(Budgets.MIN_ARENA_SIDE, Math.min(side, cells));
    }

    /** True when a point stands on the arena, up to {@code margin} blocks past its edge. */
    public boolean contains(double x, double y, double z, double margin) {
        return x >= minX - margin && x < minX + width + margin && z >= minZ - margin && z < minZ + height + margin
                && Math.abs(y - floorY) <= FLOOR_REACH;
    }

    /** Squared distance from a point to the arena's floor (0 on it). */
    public double distanceToSqr(double x, double y, double z) {
        double dx = Math.max(0, Math.max(minX - x, x - (minX + width)));
        double dz = Math.max(0, Math.max(minZ - z, z - (minZ + height)));
        double dy = y - floorY;
        return dx * dx + dy * dy + dz * dz;
    }
}
