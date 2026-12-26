package za.co.neroland.neroarcade.client.render;

import za.co.neroland.nerolandcore.client.mesh.QuadMesh;
import za.co.neroland.neroarcade.client.screen.EntityPositions;
import za.co.neroland.neroarcade.client.screen.SpriteMap;
import za.co.neroland.neroarcade.runtime.Cell;
import za.co.neroland.neroarcade.runtime.Entities;
import za.co.neroland.neroarcade.runtime.EntityKind;
import za.co.neroland.neroarcade.runtime.MatchState;

/**
 * The Holo-Arena's shapes (one block per cell, origin at the arena's north-west floor corner): the glowing waist-high
 * walls, merged into as few quads as possible, and the standing figures. It reads a match and builds meshes; nothing
 * here touches the game, so the tests build the same shapes.
 */
public final class ArenaGeometry {

    /** Wall height in blocks: waist high, so players see each other over the whole arena. */
    public static final float WALL_HEIGHT = 0.9F;
    /** The rail around the arena. */
    public static final float RAIL_HEIGHT = 0.22F;
    /** The figure atlas is the 64x64 screen buffer as an 8x8 grid of 8 px sprites. */
    public static final int ATLAS_SIDE = 8;

    /** Rows of the atlas. Pawns take two frames per seat; hazards and pickups are indexed by sprite. */
    public static final int ATLAS_PAWNS = 0;
    public static final int ATLAS_HAZARDS = 8;
    public static final int ATLAS_PICKUPS = 24;
    public static final int ATLAS_EXIT = 32;
    public static final int ATLAS_SHOT = 33;
    public static final int ATLAS_ENEMY_SHOT = 34;
    public static final int ATLAS_MARKER = 35;

    private static final byte NONE = 0;
    private static final byte WALL = 1;
    private static final byte LOCKED = 2;
    private static final byte BLOCK = 3;

    private ArenaGeometry() {
    }

    /**
     * Which cells stand up as walls, row by row: 0 for none, else the colour class. Cells hidden by the game's fog
     * stay flat, so the hologram never shows more than the screen does.
     */
    public static byte[] wallCells(MatchState state) {
        int w = state.width();
        int h = state.height();
        byte[] out = new byte[w * h];
        for (int i = 0; i < out.length; i++) {
            byte cell = state.cellAt(i);
            if (Cell.blocks(cell) && cell != Cell.VOID && !fogged(state, i % w, i / w)) {
                out[i] = cell == Cell.BLOCK ? BLOCK : cell == Cell.EXIT_LOCKED ? LOCKED : WALL;
            }
        }
        return out;
    }

    /** Changes when the walls, their size or their colours do. */
    public static long version(byte[] cells, int width, int theme) {
        long hash = 0xcbf29ce484222325L ^ width * 31L + theme;
        for (byte cell : cells) {
            hash = (hash ^ cell) * 0x100000001b3L;
        }
        return hash;
    }

    /** True when the fog chip hides this cell: further than its radius from every pawn. */
    public static boolean fogged(MatchState state, int cx, int cy) {
        int radius = state.fogRadius();
        if (radius <= 0) {
            return false;
        }
        for (int i = 0; i < state.entityCount(); i++) {
            int id = state.entityIdAt(i);
            if (state.get(id, Entities.KIND) == EntityKind.PAWN.ordinal()) {
                int dx = (state.get(id, Entities.X) >> MatchState.FP_SHIFT) - cx;
                int dy = (state.get(id, Entities.Y) >> MatchState.FP_SHIFT) - cy;
                if (dx * dx + dy * dy <= radius * radius) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The walls and the rail around the arena, at most {@link RenderPlan#ARENA_WALL_QUADS} quads. A maze too fine for
     * that keeps its wall tops and loses its sides.
     *
     * @param wall   ARGB of walls
     * @param locked ARGB of locked exits
     * @param block  ARGB of settled blocks
     * @param rail   ARGB of the rail
     */
    public static QuadMesh walls(byte[] cells, int width, int height, int wall, int locked, int block, int rail) {
        QuadMesh.Builder full = QuadMesh.builder(RenderPlan.ARENA_WALL_QUADS);
        int[] colours = {0, wall, locked, block};
        rail(full, width, height, rail);
        tops(full, cells, width, height, colours);
        sides(full, cells, width, height, colours);
        QuadMesh mesh = full.build();
        if (!mesh.truncated()) {
            return mesh;
        }
        QuadMesh.Builder flat = QuadMesh.builder(RenderPlan.ARENA_WALL_QUADS);
        rail(flat, width, height, rail);
        tops(flat, cells, width, height, colours);
        return flat.build();
    }

    private static void rail(QuadMesh.Builder mesh, int width, int height, int argb) {
        mesh.box(0, 0, 0, width, RAIL_HEIGHT, height,
                QuadMesh.NORTH | QuadMesh.SOUTH | QuadMesh.WEST | QuadMesh.EAST, argb);
    }

    private static void tops(QuadMesh.Builder mesh, byte[] cells, int width, int height, int[] colours) {
        boolean[] done = new boolean[cells.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                byte kind = cells[y * width + x];
                if (kind == NONE || done[y * width + x]) {
                    continue;
                }
                int x1 = x + 1;
                while (x1 < width && cells[y * width + x1] == kind && !done[y * width + x1]) {
                    x1++;
                }
                int y1 = y + 1;
                while (y1 < height && rowIs(cells, done, width, y1, x, x1, kind)) {
                    y1++;
                }
                for (int cy = y; cy < y1; cy++) {
                    for (int cx = x; cx < x1; cx++) {
                        done[cy * width + cx] = true;
                    }
                }
                mesh.box(x, 0, y, x1, WALL_HEIGHT, y1, QuadMesh.UP, colours[kind]);
            }
        }
    }

    private static boolean rowIs(byte[] cells, boolean[] done, int width, int y, int x0, int x1, byte kind) {
        for (int x = x0; x < x1; x++) {
            if (cells[y * width + x] != kind || done[y * width + x]) {
                return false;
            }
        }
        return true;
    }

    private static void sides(QuadMesh.Builder mesh, byte[] cells, int width, int height, int[] colours) {
        for (int y = 0; y < height; y++) {
            for (int side = -1; side <= 1; side += 2) {
                int x = 0;
                while (x < width) {
                    byte kind = open(cells, width, height, x, y, 0, side);
                    int from = x++;
                    if (kind == NONE) {
                        continue;
                    }
                    while (x < width && open(cells, width, height, x, y, 0, side) == kind) {
                        x++;
                    }
                    mesh.box(from, 0, y, x, WALL_HEIGHT, y + 1, side < 0 ? QuadMesh.NORTH : QuadMesh.SOUTH,
                            colours[kind]);
                }
            }
        }
        for (int x = 0; x < width; x++) {
            for (int side = -1; side <= 1; side += 2) {
                int y = 0;
                while (y < height) {
                    byte kind = open(cells, width, height, x, y, side, 0);
                    int from = y++;
                    if (kind == NONE) {
                        continue;
                    }
                    while (y < height && open(cells, width, height, x, y, side, 0) == kind) {
                        y++;
                    }
                    mesh.box(x, 0, from, x + 1, WALL_HEIGHT, y, side < 0 ? QuadMesh.WEST : QuadMesh.EAST,
                            colours[kind]);
                }
            }
        }
    }

    /** The colour class of a wall cell whose neighbour in that direction is not a wall, else 0. */
    private static byte open(byte[] cells, int width, int height, int x, int y, int dx, int dy) {
        byte kind = cells[y * width + x];
        int nx = x + dx;
        int ny = y + dy;
        boolean covered = nx >= 0 && ny >= 0 && nx < width && ny < height && cells[ny * width + nx] != NONE;
        return covered ? NONE : kind;
    }

    /** The floor as one quad showing the part of a screen texture the board covers. */
    public static QuadMesh floor(int width, int height, float u0, float v0, float u1, float v1, int argb) {
        return QuadMesh.builder(1).quad(0, 0, 0, 0, 0, height, width, 0, height, width, 0, 0, u0, v0, u1, v1, argb)
                .build();
    }

    /**
     * The entities as standing figures, two crossed quads each, textured from the figure atlas. The walking player's
     * own pawn is a mark on the floor under them instead, because they are the figure.
     *
     * @param walkingSeat the seat this client's player walks for, or -1
     */
    public static QuadMesh figures(MatchState state, SpriteMap map, EntityPositions positions, int walkingSeat,
            float ticks) {
        QuadMesh.Builder mesh = QuadMesh.builder(RenderPlan.ARENA_FIGURES * 2);
        int frame = (int) (ticks / 8) & 1;
        int drawn = 0;
        for (int i = 0; i < state.entityCount() && drawn < RenderPlan.ARENA_FIGURES; i++) {
            int id = state.entityIdAt(i);
            if ((state.get(id, Entities.FLAGS) & Entities.F_HIDDEN) != 0) {
                continue;
            }
            int px = positions.x(state, id);
            int py = positions.y(state, id);
            if (fogged(state, px >> MatchState.FP_SHIFT, py >> MatchState.FP_SHIFT)) {
                continue;
            }
            float x = px / 256F + 0.5F;
            float z = py / 256F + 0.5F;
            int owner = state.get(id, Entities.OWNER);
            EntityKind kind = EntityKind.byOrdinal(state.get(id, Entities.KIND));
            drawn++;
            if (kind == EntityKind.PAWN && walkingSeat >= 0 && owner == walkingSeat) {
                decal(mesh, x, z, sprite(map, kind, state.tag(id), owner, frame));
                continue;
            }
            float bob = (float) Math.sin((ticks + id * 7) * 0.12F) * 0.06F;
            switch (kind) {
                case PAWN -> figure(mesh, x, z, 0.02F, 0.52F, sprite(map, kind, state.tag(id), owner, frame));
                case SEGMENT -> figure(mesh, x, z, 0.02F, 0.38F, sprite(map, kind, state.tag(id), owner, frame));
                case HAZARD -> figure(mesh, x, z, 0.02F, 0.48F, sprite(map, kind, state.tag(id), owner, frame));
                case PICKUP -> figure(mesh, x, z, 0.3F + bob, 0.28F, sprite(map, kind, state.tag(id), owner, frame));
                case EXIT -> figure(mesh, x, z, 0.02F, 0.5F, ATLAS_EXIT);
                case PROJECTILE -> figure(mesh, x, z, 0.35F, 0.16F, owner >= 0 ? ATLAS_SHOT : ATLAS_ENEMY_SHOT);
                case MARKER -> decal(mesh, x, z, ATLAS_MARKER);
            }
        }
        return mesh.build();
    }

    /** The atlas sprite of an entity that has its own art. */
    static int sprite(SpriteMap map, EntityKind kind, int tag, int owner, int frame) {
        return switch (kind) {
            case PAWN -> ATLAS_PAWNS + Math.floorMod(owner, 4) * 2 + frame;
            case SEGMENT -> ATLAS_PAWNS + Math.floorMod(owner, 4) * 2 + 1;
            case HAZARD -> ATLAS_HAZARDS + map.hazard(tag) * 2 + frame;
            case PICKUP -> ATLAS_PICKUPS + map.pickup(tag);
            default -> ATLAS_MARKER;
        };
    }

    private static void figure(QuadMesh.Builder mesh, float x, float z, float y, float half, int sprite) {
        float u = sprite % ATLAS_SIDE / (float) ATLAS_SIDE;
        float v = sprite / ATLAS_SIDE / (float) ATLAS_SIDE;
        float s = 1F / ATLAS_SIDE;
        float d = half * 0.7071F;
        float top = y + half * 2;
        mesh.quad(x - d, top, z - d, x - d, y, z - d, x + d, y, z + d, x + d, top, z + d, u, v, u + s, v + s, -1);
        mesh.quad(x - d, top, z + d, x - d, y, z + d, x + d, y, z - d, x + d, top, z - d, u, v, u + s, v + s, -1);
    }

    private static void decal(QuadMesh.Builder mesh, float x, float z, int sprite) {
        float u = sprite % ATLAS_SIDE / (float) ATLAS_SIDE;
        float v = sprite / ATLAS_SIDE / (float) ATLAS_SIDE;
        float s = 1F / ATLAS_SIDE;
        mesh.quad(x - 0.5F, 0.02F, z - 0.5F, x - 0.5F, 0.02F, z + 0.5F, x + 0.5F, 0.02F, z + 0.5F, x + 0.5F, 0.02F,
                z - 0.5F, u, v, u + s, v + s, -1);
    }

    /** What an arena shows this frame. */
    public record Scene(MatchState state, SpriteMap map, EntityPositions positions, int walkingSeat) {
    }
}
