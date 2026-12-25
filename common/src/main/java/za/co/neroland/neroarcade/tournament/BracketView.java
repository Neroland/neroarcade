package za.co.neroland.neroarcade.tournament;

import java.util.ArrayList;
import java.util.List;

/**
 * A tournament as a screen shows it: entrant numbers and scores, no players. Arrays are compact so the same value
 * travels in the desk's update tag and in the desk menu's data slots.
 *
 * @param phase       sign-up, running or done
 * @param format      knockout or score attack
 * @param entrants    how many signed up
 * @param first       entrant number called first, 0 for nobody
 * @param second      entrant number called second, 0 for nobody (always 0 in a score attack)
 * @param secondsLeft until sign-up closes or the call runs out
 * @param champion    the winner's number once done, else 0
 * @param board       knockout: the bracket as a heap (cell 1 the champion; an entrant number, 0 for a bye); score
 *                    attack: each entrant's best score. {@link #WAITING} = nothing yet
 */
public record BracketView(Tournament.Phase phase, Tournament.Format format, int entrants, int first, int second,
        int secondsLeft, int champion, int[] board) {

    public static final int WAITING = Integer.MIN_VALUE;

    private static final int HEAD = 7;

    /** Flat form for an int-array tag. */
    public int[] pack() {
        int[] out = new int[HEAD + board.length];
        out[0] = phase.ordinal();
        out[1] = format.ordinal();
        out[2] = entrants;
        out[3] = first;
        out[4] = second;
        out[5] = secondsLeft;
        out[6] = champion;
        System.arraycopy(board, 0, out, HEAD, board.length);
        return out;
    }

    /** The view in {@code packed}, or null when it holds none. */
    public static BracketView unpack(int[] packed) {
        if (packed == null || packed.length < HEAD || packed[0] < 0 || packed[0] >= Tournament.Phase.values().length
                || packed[1] < 0 || packed[1] >= Tournament.Format.values().length) {
            return null;
        }
        int[] board = new int[Math.min(packed.length - HEAD, Tournament.MAX_ENTRANTS * 2)];
        System.arraycopy(packed, HEAD, board, 0, board.length);
        return new BracketView(Tournament.Phase.values()[packed[0]], Tournament.Format.values()[packed[1]], packed[2],
                packed[3], packed[4], packed[5], packed[6], board);
    }

    /** A score attack's entrant numbers, best score first; those without a score last, in sign-up order. */
    public List<Integer> ranking() {
        List<Integer> out = new ArrayList<>();
        for (int i = 1; i <= board.length; i++) {
            out.add(i);
        }
        out.sort((a, b) -> Integer.compare(board[b - 1], board[a - 1]));
        return out;
    }
}
