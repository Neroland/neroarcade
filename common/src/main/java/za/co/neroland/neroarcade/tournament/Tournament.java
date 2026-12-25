package za.co.neroland.neroarcade.tournament;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * One tournament: sign-up, the bracket or the score table, and the final placing. Pure rules over player ids and game
 * ticks, with no world access. It lives in the memory of its {@link TournamentDeskBlockEntity} and nowhere else: it is
 * never saved, so a restart cancels it, and it is only ever shown as entrant numbers.
 *
 * <p>A two-seat versus game is a {@link Format#KNOCKOUT}: first signed up is seeded first, spare places are byes, and a
 * draw is replayed up to {@link #MAX_REPLAYS} times before the earlier sign-up goes through. A one-seat game is a
 * {@link Format#SCORE_ATTACK}: everyone plays {@link #RUNS} runs in turn and the best score counts. A called player who
 * does not take a seat in {@link #CALL_TICKS} loses that match or that run.
 */
public final class Tournament {

    public enum Format {
        KNOCKOUT,
        SCORE_ATTACK
    }

    public enum Phase {
        SIGN_UP,
        RUNNING,
        DONE
    }

    /** One seat's line of a finished match. */
    public record Line(UUID player, int score, int rank, boolean dropped) {
    }

    public static final int MAX_ENTRANTS = 16;
    public static final int MIN_KNOCKOUT = 4;
    public static final int MIN_SCORE_ATTACK = 2;
    public static final int RUNS = 3;
    public static final int MAX_REPLAYS = 2;
    public static final int SIGN_UP_TICKS = 5 * 60 * 20;
    public static final int CALL_TICKS = 60 * 20;
    public static final int MAX_TICKS = 2 * 60 * 60 * 20;

    /** Bracket cell: nobody (a bye, or both players missing). */
    public static final int NOBODY = -1;
    /** Bracket cell: not played yet. */
    public static final int OPEN = -2;

    private static final class Entrant {
        private @Nullable UUID player;
        private int runs;
        private boolean scored;
        private int best;

        private Entrant(UUID player) {
            this.player = player;
        }
    }

    private final Format format;
    private final List<Entrant> entrants = new ArrayList<>();
    private Phase phase = Phase.SIGN_UP;
    private long deadline;
    private long startedAt;
    /** Knockout as a heap: cell 1 is the champion, cells {@code n} and {@code n + 1} play for cell {@code n / 2}. */
    private int[] cells = new int[0];
    private int playing;
    private int replays;
    private int callA = NOBODY;
    private int callB = NOBODY;

    public Tournament(Format format, long now) {
        this.format = format;
        this.deadline = now + SIGN_UP_TICKS;
    }

    // --- sign-up ----------------------------------------------------------------------------------

    public Format format() {
        return format;
    }

    public Phase phase() {
        return phase;
    }

    public int minimum() {
        return format == Format.KNOCKOUT ? MIN_KNOCKOUT : MIN_SCORE_ATTACK;
    }

    public int count() {
        return entrants.size();
    }

    /** Signs a player up. @return false when closed, full or already in */
    public boolean join(UUID player) {
        if (phase != Phase.SIGN_UP || entrants.size() >= MAX_ENTRANTS || numberOf(player) > 0) {
            return false;
        }
        entrants.add(new Entrant(player));
        return true;
    }

    /** Takes a player out: off the list during sign-up, a loss of every match still to come afterwards. */
    public boolean leave(UUID player) {
        int number = numberOf(player);
        if (number == 0) {
            return false;
        }
        if (phase == Phase.SIGN_UP) {
            entrants.remove(number - 1);
        } else {
            entrants.get(number - 1).player = null;
        }
        return true;
    }

    /** The player's entrant number (1..16, in sign-up order), or 0. */
    public int numberOf(UUID player) {
        for (int i = 0; i < entrants.size(); i++) {
            if (player.equals(entrants.get(i).player)) {
                return i + 1;
            }
        }
        return 0;
    }

    /** Closes sign-up and calls the first match. @return false when too few signed up */
    public boolean start(long now) {
        if (phase != Phase.SIGN_UP || entrants.size() < minimum()) {
            return false;
        }
        phase = Phase.RUNNING;
        startedAt = now;
        if (format == Format.KNOCKOUT) {
            int size = Integer.highestOneBit(entrants.size() - 1) * 2;
            cells = new int[size * 2];
            Arrays.fill(cells, OPEN);
            int[] order = seeding(size);
            for (int i = 0; i < size; i++) {
                cells[size + i] = order[i] < entrants.size() ? order[i] : NOBODY;
            }
        }
        next(now);
        return true;
    }

    /** Seeds in bracket order, so the first two seeds can only meet in the final and byes go to the top seeds. */
    static int[] seeding(int size) {
        int[] order = {0};
        while (order.length < size) {
            int[] wider = new int[order.length * 2];
            for (int i = 0; i < order.length; i++) {
                boolean flip = i % 2 == 1;
                int other = wider.length - 1 - order[i];
                wider[i * 2] = flip ? other : order[i];
                wider[i * 2 + 1] = flip ? order[i] : other;
            }
            order = wider;
        }
        return order;
    }

    // --- running ----------------------------------------------------------------------------------

    /** The players who are up now (one for a score run, two for a knockout match). */
    public List<UUID> called() {
        List<UUID> out = new ArrayList<>(2);
        for (int index : new int[] {callA, callB}) {
            UUID player = index < 0 ? null : entrants.get(index).player;
            if (phase == Phase.RUNNING && player != null) {
                out.add(player);
            }
        }
        return out;
    }

    /** Whether {@code player} may take a seat: anyone before and after, only the called while it runs. */
    public boolean mayPlay(UUID player) {
        return phase != Phase.RUNNING || called().contains(player);
    }

    /** Ticks until sign-up closes or the call runs out. */
    public int ticksLeft(long now) {
        return phase == Phase.DONE ? 0 : (int) Math.max(0, Math.min(Integer.MAX_VALUE, deadline - now));
    }

    /** Whether the whole tournament has run longer than it may. */
    public boolean overtime(long now) {
        return phase == Phase.RUNNING && now - startedAt > MAX_TICKS;
    }

    /**
     * One tick of a call.
     *
     * @param seated  the called players who hold a seat now
     * @param playing their match is running: the call clock waits
     */
    public void tick(long now, Set<UUID> seated, boolean playing) {
        if (phase != Phase.RUNNING) {
            return;
        }
        if (playing) {
            deadline = now + CALL_TICKS;
            return;
        }
        boolean a = present(callA);
        boolean b = present(callB);
        if (format == Format.SCORE_ATTACK) {
            if (!a || now >= deadline) {
                entrants.get(callA).runs++;
                next(now);
            }
            return;
        }
        if (!a || !b) {
            settle(a ? callA : b ? callB : NOBODY, now); // someone left the tournament
        } else if (now >= deadline) {
            boolean aHere = seated.contains(entrants.get(callA).player);
            boolean bHere = seated.contains(entrants.get(callB).player);
            if (aHere && bHere) {
                deadline = now + CALL_TICKS; // both are here: the cabinet is slow, not they
            } else {
                settle(aHere ? callA : bHere ? callB : NOBODY, now);
            }
        }
    }

    private boolean present(int index) {
        return index >= 0 && entrants.get(index).player != null;
    }

    /**
     * The result of a match on this bus. Ignored unless every called player was in it.
     *
     * @return true when it counted
     */
    public boolean result(List<Line> lines, long now) {
        if (phase != Phase.RUNNING) {
            return false;
        }
        Line a = line(lines, callA);
        Line b = line(lines, callB);
        if (a == null || format == Format.KNOCKOUT && b == null) {
            return false;
        }
        if (format == Format.SCORE_ATTACK) {
            Entrant entrant = entrants.get(callA);
            entrant.runs++;
            if (!entrant.scored || a.score() > entrant.best) {
                entrant.scored = true;
                entrant.best = a.score();
            }
            next(now);
        } else if (a.dropped() != b.dropped()) {
            settle(a.dropped() ? callB : callA, now);
        } else if (a.rank() != b.rank()) {
            settle(a.rank() < b.rank() ? callA : callB, now);
        } else {
            replay(now);
        }
        return true;
    }

    /** The called match ended without a result (everyone left, or the cabinet stopped). */
    public void abandoned(long now) {
        if (phase != Phase.RUNNING) {
            return;
        }
        if (format == Format.SCORE_ATTACK) {
            entrants.get(callA).runs++;
            next(now);
        } else {
            replay(now);
        }
    }

    private @Nullable Line line(List<Line> lines, int index) {
        UUID player = index < 0 ? null : entrants.get(index).player;
        for (Line line : lines) {
            if (line.player().equals(player)) {
                return line;
            }
        }
        return null;
    }

    private void replay(long now) {
        if (++replays > MAX_REPLAYS) {
            settle(Math.min(callA, callB), now);
        } else {
            deadline = now + CALL_TICKS;
        }
    }

    private void settle(int winner, long now) {
        cells[playing] = winner;
        next(now);
    }

    /** Calls the next match or run, or finishes. */
    private void next(long now) {
        replays = 0;
        callA = NOBODY;
        callB = NOBODY;
        deadline = now + CALL_TICKS;
        if (format == Format.SCORE_ATTACK) {
            for (int run = 0; run < RUNS; run++) {
                for (int i = 0; i < entrants.size(); i++) {
                    if (entrants.get(i).player != null && entrants.get(i).runs == run) {
                        callA = i;
                        return;
                    }
                }
            }
            phase = Phase.DONE;
            return;
        }
        for (int width = cells.length / 4; width >= 1; width /= 2) {
            for (int cell = width; cell < width * 2; cell++) {
                if (cells[cell] != OPEN) {
                    continue;
                }
                int a = cells[cell * 2];
                int b = cells[cell * 2 + 1];
                if (a == NOBODY || b == NOBODY) {
                    cells[cell] = a == NOBODY ? b : a;
                    continue;
                }
                playing = cell;
                callA = a;
                callB = b;
                return;
            }
        }
        phase = Phase.DONE;
    }

    // --- outcome ----------------------------------------------------------------------------------

    /**
     * Up to three placed entrants, best first; a null entry is a place whose player left. A knockout's third place is
     * the semi-finalist the champion beat; a score attack ranks by best score, ties to the earlier sign-up. Empty
     * until done.
     */
    public List<@Nullable UUID> podium() {
        List<UUID> out = new ArrayList<>(3);
        if (phase != Phase.DONE) {
            return out;
        }
        for (int index : placed()) {
            out.add(entrants.get(index).player);
        }
        return out;
    }

    private List<Integer> placed() {
        List<Integer> out = new ArrayList<>(3);
        if (format == Format.SCORE_ATTACK) {
            for (int i = 0; i < entrants.size(); i++) {
                if (entrants.get(i).scored) {
                    out.add(i);
                }
            }
            out.sort((x, y) -> Integer.compare(entrants.get(y).best, entrants.get(x).best));
            return out.size() > 3 ? List.copyOf(out.subList(0, 3)) : out;
        }
        if (cells[1] == NOBODY) {
            return out;
        }
        out.add(cells[1]);
        int side = cells[2] == cells[1] ? 2 : 3;
        int second = cells[side == 2 ? 3 : 2];
        int third = cells[side * 2] == cells[1] ? cells[side * 2 + 1] : cells[side * 2];
        if (second != NOBODY) {
            out.add(second);
        }
        if (third != NOBODY) {
            out.add(third);
        }
        return out;
    }

    /** What screens show: numbers only, never who they are. */
    public BracketView view(long now) {
        int[] board;
        if (format == Format.KNOCKOUT) {
            board = new int[cells.length];
            for (int i = 1; i < cells.length; i++) {
                board[i] = cells[i] == OPEN ? BracketView.WAITING : cells[i] + 1;
            }
        } else {
            board = new int[entrants.size()];
            for (int i = 0; i < board.length; i++) {
                board[i] = entrants.get(i).scored ? entrants.get(i).best : BracketView.WAITING;
            }
        }
        List<Integer> places = phase == Phase.DONE ? placed() : List.of();
        return new BracketView(phase, format, entrants.size(), callA + 1, callB + 1, ticksLeft(now) / 20,
                places.isEmpty() ? 0 : places.get(0) + 1, board);
    }

    /** The current round (1-based) and how many there are, for the companion app. */
    public int round() {
        if (phase != Phase.RUNNING) {
            return 0;
        }
        return format == Format.SCORE_ATTACK ? entrants.get(callA).runs + 1
                : rounds() - (31 - Integer.numberOfLeadingZeros(playing));
    }

    public int rounds() {
        return format == Format.SCORE_ATTACK ? RUNS
                : cells.length == 0 ? 0 : 30 - Integer.numberOfLeadingZeros(cells.length);
    }
}
