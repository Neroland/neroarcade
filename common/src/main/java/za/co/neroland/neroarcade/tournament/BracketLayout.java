package za.co.neroland.neroarcade.tournament;

/**
 * Where a knockout's cells sit on a two-sided bracket: the first round on the outer edges, the champion in the
 * middle. Works on {@link BracketView#board()}'s heap order (cell 1 the champion, cell {@code n}'s feeders
 * {@code 2n} and {@code 2n + 1}). Pure.
 */
public final class BracketLayout {

    private BracketLayout() {
    }

    /** Rounds from the outer edge to the champion for a heap of {@code length} cells (0 for none). */
    public static int depth(int length) {
        return length < 2 ? 0 : 30 - Integer.numberOfLeadingZeros(length);
    }

    /** Columns the whole bracket takes. */
    public static int columns(int length) {
        return 2 * depth(length) + 1;
    }

    /** Rows on each side in the first round. */
    public static int rows(int length) {
        return Math.max(1, length / 4);
    }

    private static int level(int cell) {
        return 31 - Integer.numberOfLeadingZeros(cell);
    }

    /** True for a cell drawn right of the champion. */
    public static boolean rightSide(int cell) {
        int level = level(cell);
        return level > 0 && (cell >> level - 1 & 1) == 1;
    }

    /** The column of {@code cell}, 0 at the left edge. */
    public static int column(int cell, int length) {
        int level = level(cell);
        return rightSide(cell) ? depth(length) + level : depth(length) - level;
    }

    /** The middle of {@code cell} down its side, in 0..{@code height}. */
    public static int centreY(int cell, int height) {
        int level = level(cell);
        if (level == 0) {
            return height / 2;
        }
        int onSide = 1 << level - 1;
        int index = cell & onSide - 1;
        return height * (2 * index + 1) / (2 * onSide);
    }
}
