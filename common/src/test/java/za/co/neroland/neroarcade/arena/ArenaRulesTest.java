package za.co.neroland.neroarcade.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroarcade.runtime.SeatInput;

/** The arena's rectangle around its projector, and how a walking player steers a pawn. */
class ArenaRulesTest {

    private static int walk(double x, double z, boolean both) {
        // the pawn sits in cell 5, 5
        return WalkInput.towards(x, z, 5 * 256, 5 * 256, both, false, false, 0F).buttons();
    }

    @Test
    void oneCellIsOneBlockAroundTheProjector() {
        ArenaFootprint a = ArenaFootprint.around(100, 64, -20, 16, 24);
        assertEquals(new ArenaFootprint(92, 65, -32, 16, 24), a);
        assertTrue(a.contains(92, 65, -32, 0) && a.contains(107.9, 65, -8.1, 0));
        assertFalse(a.contains(108, 65, -20, 0));
        assertFalse(a.contains(91.9, 65, -20, 0));
        assertTrue(a.contains(91.5, 65, -20, 1), "the margin");
        assertFalse(a.contains(100, 69, -20, 1), "a floor above");
        assertEquals(0, a.distanceToSqr(100, 65, -20));
        assertEquals(25, a.distanceToSqr(111, 65, -36), 1.0E-9);
    }

    @Test
    void thePawnFollowsTheFeetAndRestsUnderThem() {
        assertEquals(0, walk(5.0, 5.0, true));
        assertEquals(0, walk(5.5, 4.5, true), "inside the dead zone");
        assertEquals(SeatInput.RIGHT, walk(6, 5, true));
        assertEquals(SeatInput.LEFT, walk(4, 5, true));
        assertEquals(SeatInput.DOWN, walk(5, 6, true));
        assertEquals(SeatInput.UP, walk(5, 4, true));
        assertEquals(SeatInput.RIGHT | SeatInput.UP, walk(7, 3, true));
    }

    @Test
    void aFourWayPawnTakesTheLongerSideFirst() {
        assertEquals(SeatInput.RIGHT, walk(8, 3, false));
        assertEquals(SeatInput.UP, walk(6, 2, false));
        assertEquals(SeatInput.DOWN, walk(5.2, 6, false));
    }

    @Test
    void jumpAndSneakAreTheButtonsAndTheLookIsTheAim() {
        SeatInput in = WalkInput.towards(5, 5, 1280, 1280, true, true, true, -90F);
        assertEquals(SeatInput.A | SeatInput.B, in.buttons());
        assertEquals(SeatInput.of(SeatInput.A | SeatInput.B, 127, 0), in, "east");
        assertEquals(SeatInput.of(0, 0, 127), WalkInput.towards(5, 5, 1280, 1280, true, false, false, 0F), "south");
        assertEquals(SeatInput.A, WalkInput.standing(true, false).buttons());
        assertEquals(SeatInput.START, WalkInput.lobby(true).buttons());
        assertEquals(SeatInput.NONE, WalkInput.lobby(false));
    }
}
