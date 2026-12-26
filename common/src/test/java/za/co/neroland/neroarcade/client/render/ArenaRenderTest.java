package za.co.neroland.neroarcade.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.client.mesh.QuadMesh;
import za.co.neroland.neroarcade.client.screen.EntityPositions;
import za.co.neroland.neroarcade.client.screen.SpriteMap;
import za.co.neroland.neroarcade.game.CartridgeValidator;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.module.TestModules;
import za.co.neroland.neroarcade.runtime.Budgets;
import za.co.neroland.neroarcade.runtime.HeadlessMatch;
import za.co.neroland.neroarcade.runtime.Replay;
import za.co.neroland.neroarcade.runtime.SeatInput;
import za.co.neroland.neroarcade.runtime.ShippedReplays;

/** The Holo-Arena's meshes: merged walls inside their budget, figures inside theirs, and at most two arenas standing. */
class ArenaRenderTest {

    private static final int WALL = 0xFF102030;
    private static final int RAIL = 0xFF405060;

    private static QuadMesh walls(byte[] cells, int width) {
        return ArenaGeometry.walls(cells, width, cells.length / width, WALL, WALL, WALL, RAIL);
    }

    @Test
    void anOpenArenaIsOnlyItsRail() {
        assertEquals(4, walls(new byte[256], 16).size());
    }

    @Test
    void aWallRunIsOneBoxWithNoInnerFaces() {
        byte[] cells = new byte[256];
        for (int x = 2; x < 10; x++) {
            cells[5 * 16 + x] = 1;
        }
        QuadMesh mesh = walls(cells, 16);
        assertEquals(4 + 5, mesh.size(), "a top and four sides");
        float left = Float.MAX_VALUE;
        float right = 0;
        for (int corner = 0; corner < 4; corner++) {
            left = Math.min(left, mesh.position(4, corner, 0));
            right = Math.max(right, mesh.position(4, corner, 0));
            assertEquals(ArenaGeometry.WALL_HEIGHT, mesh.position(4, corner, 1), 1.0E-6F);
        }
        assertEquals(2F, left);
        assertEquals(10F, right);
    }

    @Test
    void theWorstBoardStaysInsideTheBudget() {
        int side = Budgets.HARD_MAX_ARENA_SIDE;
        byte[] cells = new byte[side * side];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = (byte) ((i % side + i / side) % 2);
        }
        QuadMesh mesh = walls(cells, side);
        assertTrue(mesh.size() <= RenderPlan.ARENA_WALL_QUADS, "quads: " + mesh.size());
        assertTrue(RenderPlan.ARENAS_STANDING * RenderPlan.ARENA_MAX <= ArcadeBerStats.VERTEX_BUDGET / 4);
    }

    @Test
    void everyShippedGameStandsUp() throws Exception {
        TestModules.installShipped();
        for (String slug : ShippedReplays.SLUGS) {
            Replay replay = ShippedReplays.bySlug(slug).orElseThrow();
            ResolvedGame game = CartridgeValidator.validate(replay.gameDef());
            HeadlessMatch match = HeadlessMatch.of(game, replay.seats(), 5L);
            SeatInput[] idle = new SeatInput[replay.seats()];
            Arrays.fill(idle, SeatInput.NONE);
            for (int i = 0; i < Budgets.COUNTDOWN_TICKS + 5 && match.result().isEmpty(); i++) {
                match.step(idle);
            }
            SpriteMap map = SpriteMap.of(game);
            byte[] cells = ArenaGeometry.wallCells(match.state());
            QuadMesh mesh = walls(cells, match.state().width());
            assertFalse(mesh.truncated(), slug);
            QuadMesh figures = ArenaGeometry.figures(match.state(), map, EntityPositions.AUTHORITATIVE, -1, 3F);
            assertFalse(figures.isEmpty(), slug + " shows nobody");
            assertTrue(figures.size() <= RenderPlan.ARENA_FIGURES * 2, slug);
            for (int q = 0; q < figures.size(); q++) {
                for (int corner = 0; corner < 4; corner++) {
                    assertTrue(figures.uv(q, corner, 0) >= 0 && figures.uv(q, corner, 0) <= 1
                            && figures.uv(q, corner, 1) >= 0 && figures.uv(q, corner, 1) <= 1, slug);
                }
            }
        }
    }

    @Test
    void theMeshIsRebuiltOnlyWhenTheWallsOrTheThemeChange() {
        byte[] cells = new byte[256];
        long before = ArenaGeometry.version(cells, 16, 0);
        assertEquals(before, ArenaGeometry.version(cells.clone(), 16, 0));
        assertNotEquals(before, ArenaGeometry.version(cells, 16, 1));
        cells[9] = 1;
        assertNotEquals(before, ArenaGeometry.version(cells, 16, 0));
    }

    @Test
    void theNearestTwoArenasStandAndOneThatIsGoneMakesRoom() {
        NearestArenas arenas = new NearestArenas();
        assertTrue(arenas.offer(1, 100, 0));
        assertTrue(arenas.offer(2, 50, 0));
        assertFalse(arenas.offer(3, 200, 0));
        assertTrue(arenas.offer(4, 10, 0));
        assertFalse(arenas.offer(1, 100, 1), "two nearer ones now");
        assertTrue(arenas.offer(3, 200, 50), "the others were not drawn for a while");
        assertTrue(arenas.offer(8, 200, 50));
        assertFalse(arenas.offer(9, 200, 50), "equally far: the lower key stays");
    }
}
