package za.co.neroland.neroarcade.tournament;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.cabinet.HotSeat;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.module.ModuleFlag;
import za.co.neroland.neroarcade.module.ModuleType;

/** What a desk accepts. Pure. */
public final class DeskRules {

    private DeskRules() {
    }

    /**
     * The format a game is played in: a one-seat game is a score attack, a two-seat versus game a knockout. Anything
     * else (hot-seat turns, co-op, more seats) has no fair one-against-one result and is refused.
     */
    public static Optional<Tournament.Format> formatOf(@Nullable ResolvedGame game) {
        if (game == null || HotSeat.is(game)) {
            return Optional.empty();
        }
        if (game.seats() == 1) {
            return Optional.of(Tournament.Format.SCORE_ATTACK);
        }
        return game.seats() == 2 && game.flags(ModuleType.MULTIPLAYER).contains(ModuleFlag.RUNTIME_OPPONENT)
                ? Optional.of(Tournament.Format.KNOCKOUT) : Optional.empty();
    }
}
