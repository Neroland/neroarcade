package za.co.neroland.neroarcade.tournament;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroarcade.tournament.Tournament.Format;
import za.co.neroland.neroarcade.tournament.Tournament.Line;
import za.co.neroland.neroarcade.tournament.Tournament.Phase;

/** The tournament rules without a world: sign-up, seeding, forfeits, replays, score runs and the podium. */
class TournamentTest {

    private static UUID player(int number) {
        return new UUID(7, number);
    }

    private static Tournament signUp(Format format, int entrants) {
        Tournament t = new Tournament(format, 0);
        for (int i = 1; i <= entrants; i++) {
            assertTrue(t.join(player(i)));
        }
        return t;
    }

    private static Tournament started(Format format, int entrants) {
        Tournament t = signUp(format, entrants);
        assertTrue(t.start(0));
        return t;
    }

    /** Plays the called match; the entrant with the lower number wins. */
    private static void lowerWins(Tournament t, long now) {
        List<UUID> up = t.called();
        boolean first = t.numberOf(up.get(0)) < t.numberOf(up.get(1));
        assertTrue(t.result(List.of(new Line(up.get(0), 1, first ? 1 : 2, false),
                new Line(up.get(1), 1, first ? 2 : 1, false)), now));
    }

    private static void score(Tournament t, int score) {
        assertTrue(t.result(List.of(new Line(t.called().get(0), score, 1, false)), 0));
    }

    @Test
    void signUpTakesEachPlayerOnceAndNoMoreThanSixteen() {
        Tournament t = signUp(Format.KNOCKOUT, Tournament.MAX_ENTRANTS);
        assertFalse(t.join(player(1)));
        assertFalse(t.join(player(99)));
        assertTrue(t.leave(player(1)));
        assertFalse(t.leave(player(1)));
        assertEquals(1, t.numberOf(player(2)), "numbers close up while sign-up is open");
        assertTrue(t.join(player(99)));
        assertEquals(16, t.numberOf(player(99)));
    }

    @Test
    void tooFewCannotStart() {
        assertFalse(signUp(Format.KNOCKOUT, 3).start(0));
        assertFalse(signUp(Format.SCORE_ATTACK, 1).start(0));
        Tournament t = started(Format.SCORE_ATTACK, 2);
        assertFalse(t.start(0), "once only");
        assertFalse(t.join(player(9)), "sign-up is closed");
    }

    @Test
    void topSeedsMeetLast() {
        assertArrayEquals(new int[] {0, 3, 2, 1}, Tournament.seeding(4));
        for (int size : new int[] {4, 8, 16}) {
            int[] order = Tournament.seeding(size);
            Set<Integer> all = new HashSet<>();
            boolean firstHalf = false;
            boolean secondHalf = false;
            for (int i = 0; i < size; i++) {
                all.add(order[i]);
                firstHalf |= i < size / 2 && order[i] == 0;
                secondHalf |= i >= size / 2 && order[i] == 1;
            }
            assertEquals(size, all.size());
            assertTrue(firstHalf && secondHalf, "seeds one and two are in different halves of " + size);
            for (int i = 0; i < size; i += 2) {
                assertEquals(size - 1, order[i] + order[i + 1], "a first-round pair of " + size);
            }
        }
    }

    @Test
    void everyFieldSizeEndsWithOneWinnerAfterOneMatchFewerThanEntrants() {
        for (int entrants = 4; entrants <= Tournament.MAX_ENTRANTS; entrants++) {
            Tournament t = started(Format.KNOCKOUT, entrants);
            assertEquals(entrants <= 4 ? 2 : entrants <= 8 ? 3 : 4, t.rounds());
            int matches = 0;
            int round = 1;
            while (t.phase() == Phase.RUNNING) {
                assertTrue(t.round() >= round && t.round() <= t.rounds());
                round = t.round();
                lowerWins(t, matches++);
            }
            assertEquals(entrants - 1, matches);
            List<UUID> podium = t.podium();
            assertEquals(3, podium.size());
            assertEquals(player(1), podium.get(0));
            assertEquals(player(2), podium.get(1));
            assertEquals(1, t.view(0).champion());
            assertEquals(0, t.view(0).secondsLeft());
        }
    }

    @Test
    void onlyTheCalledMayPlayWhileItRuns() {
        Tournament t = signUp(Format.KNOCKOUT, 4);
        assertTrue(t.mayPlay(player(50)), "anyone during sign-up");
        t.start(0);
        assertEquals(2, t.called().size());
        for (int i = 1; i <= 4; i++) {
            assertEquals(t.called().contains(player(i)), t.mayPlay(player(i)));
        }
        assertFalse(t.mayPlay(player(50)));
        List<UUID> up = t.called();
        assertFalse(t.result(List.of(new Line(up.get(0), 5, 1, false), new Line(player(50), 1, 2, false)), 1),
                "a match without both called players does not count");
        assertEquals(up, t.called());
    }

    @Test
    void whoeverIsMissingWhenTheCallRunsOutForfeits() {
        Tournament t = started(Format.KNOCKOUT, 4);
        List<UUID> up = t.called();
        t.tick(Tournament.CALL_TICKS - 1, Set.of(up.get(1)), false);
        assertEquals(up, t.called());
        t.tick(Tournament.CALL_TICKS, Set.of(up.get(1)), false);
        assertFalse(t.called().contains(up.get(0)));
        assertFalse(t.called().contains(up.get(1)), "through to the final, not up yet");
        lowerWins(t, 10);
        assertEquals(2, t.round());
        assertTrue(t.called().contains(up.get(1)));
        // nobody comes to the final: no champion, and it still ends
        t.tick(10 + Tournament.CALL_TICKS, Set.of(), false);
        assertEquals(Phase.DONE, t.phase());
        assertTrue(t.podium().isEmpty());
        assertEquals(0, t.view(0).champion());
    }

    @Test
    void theCallClockWaitsForAMatchAndForPlayersWhoAreHere() {
        Tournament t = started(Format.KNOCKOUT, 4);
        List<UUID> up = t.called();
        t.tick(Tournament.CALL_TICKS * 3L, Set.copyOf(up), true);
        assertEquals(up, t.called());
        assertEquals(Tournament.CALL_TICKS, t.ticksLeft(Tournament.CALL_TICKS * 3L));
        t.tick(Tournament.CALL_TICKS * 4L, Set.copyOf(up), false);
        assertEquals(up, t.called(), "both seated: the cabinet is slow, they are not");
    }

    @Test
    void aDrawIsReplayedTwiceThenTheHigherSeedGoesThrough() {
        Tournament t = started(Format.KNOCKOUT, 4);
        List<UUID> up = t.called();
        List<Line> draw = List.of(new Line(up.get(0), 5, 1, false), new Line(up.get(1), 5, 1, false));
        for (int i = 0; i < Tournament.MAX_REPLAYS; i++) {
            assertTrue(t.result(draw, i));
            assertEquals(up, t.called());
        }
        t.abandoned(9);
        assertFalse(t.called().contains(up.get(0)));
        lowerWins(t, 10);
        assertTrue(t.called().contains(player(Math.min(t.numberOf(up.get(0)), t.numberOf(up.get(1))))));
    }

    @Test
    void droppingOutLosesWhateverTheScore() {
        Tournament t = started(Format.KNOCKOUT, 4);
        List<UUID> up = t.called();
        t.result(List.of(new Line(up.get(0), 900, 1, true), new Line(up.get(1), 0, 2, false)), 0);
        lowerWins(t, 1);
        assertTrue(t.called().contains(up.get(1)));
        assertFalse(t.called().contains(up.get(0)));
    }

    @Test
    void leavingMidwayLosesTheRestAndLeavesNoIdentity() {
        Tournament t = started(Format.KNOCKOUT, 4);
        List<UUID> up = t.called();
        assertTrue(t.leave(up.get(0)));
        assertEquals(0, t.numberOf(up.get(0)));
        t.tick(1, Set.of(), false);
        assertFalse(t.called().contains(up.get(1)), "a walkover, and the next match is called");
        // a champion who is erased before the podium is read is a place with nobody in it
        Tournament two = started(Format.SCORE_ATTACK, 2);
        for (int run = 0; run < Tournament.RUNS; run++) {
            score(two, 10);
            score(two, 5);
        }
        two.leave(player(1));
        assertNull(two.podium().get(0));
        assertEquals(player(2), two.podium().get(1));
    }

    @Test
    void aScoreAttackKeepsTheBestOfThreeRuns() {
        Tournament t = started(Format.SCORE_ATTACK, 3);
        int[][] scores = {{10, 40, -5}, {30, 20, -9}, {20, 40, -7}};
        for (int run = 0; run < Tournament.RUNS; run++) {
            assertEquals(run + 1, t.round());
            for (int i = 0; i < 3; i++) {
                assertEquals(List.of(player(i + 1)), t.called());
                score(t, scores[run][i]);
            }
        }
        assertEquals(Phase.DONE, t.phase());
        assertArrayEquals(new int[] {30, 40, -5}, t.view(0).board());
        assertEquals(List.of(player(2), player(1), player(3)), t.podium());
    }

    @Test
    void aMissedRunIsSpentAndANoShowIsNotPlaced() {
        Tournament t = started(Format.SCORE_ATTACK, 2);
        long now = 0;
        for (int run = 0; run < Tournament.RUNS; run++) {
            score(t, 1);
            now += Tournament.CALL_TICKS;
            t.tick(now, Set.of(), false);
        }
        assertEquals(Phase.DONE, t.phase());
        assertEquals(List.of(player(1)), t.podium());
        assertEquals(BracketView.WAITING, t.view(0).board()[1]);
    }

    @Test
    void aTournamentHasAnEndAndAnythingFinishesIt() {
        Tournament t = started(Format.KNOCKOUT, 4);
        assertFalse(t.overtime(Tournament.MAX_TICKS));
        assertTrue(t.overtime(Tournament.MAX_TICKS + 1L));
        Random random = new Random(11);
        for (int game = 0; game < 400; game++) {
            Format format = game % 2 == 0 ? Format.KNOCKOUT : Format.SCORE_ATTACK;
            Tournament any = started(format, 4 + random.nextInt(13));
            long now = 0;
            int steps = 0;
            while (any.phase() == Phase.RUNNING) {
                assertTrue(steps++ < 400, "it never ends");
                now += random.nextInt(Tournament.CALL_TICKS * 2);
                List<UUID> up = any.called();
                switch (random.nextInt(4)) {
                    case 0 -> any.abandoned(now);
                    case 1 -> any.leave(player(1 + random.nextInt(16)));
                    case 2 -> any.result(up.stream().map(p -> new Line(p, random.nextInt(5), 1 + random.nextInt(2),
                            random.nextInt(4) == 0)).toList(), now);
                    default -> any.tick(now, up.isEmpty() ? Set.of() : Set.of(up.get(0)), random.nextBoolean());
                }
                any.view(now);
            }
            assertTrue(any.podium().size() <= 3);
        }
    }
}
