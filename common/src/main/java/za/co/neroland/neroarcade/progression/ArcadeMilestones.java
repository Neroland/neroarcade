package za.co.neroland.neroarcade.progression;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.event.ThresholdEvents;
import za.co.neroland.nerolandcore.progression.ProgressionGates;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.privacy.Tombstones;

/**
 * NeroArcade's progression records (003 §9). Two kinds, never mixed:
 *
 * <ul>
 *   <li><b>Threshold channels</b> (world facts, {@code "scope":"server"} quests only): {@link #MATCH_WON},
 *       {@link #CARTRIDGE_PUBLISHED}, {@link #RECORD_SET}, {@link #TOURNAMENT_FINISHED}. The scope is a <b>place or system</b> — a cartridge id (the
 *       board's key), or {@code "exchange"} — <b>never a player</b>; the value is the world's running count and the threshold
 *       the highest rung at or below it.</li>
 *   <li><b>Player gates</b> (personal milestones, offline-safe): {@link #FIRST_CARTRIDGE}, {@link #FIRST_PUBLISHED},
 *       {@link #FIRST_VERSUS_WIN}, {@link #FIRST_RECORD}, defined in {@code data/neroarcade/neroland_gates/}. Opening one twice is a no-op.</li>
 * </ul>
 *
 * Everything goes through a {@link Sink} so the rules run in a plain JVM; the game installs {@link #CORE}. Server
 * thread only. Nothing here logs a player.
 */
public final class ArcadeMilestones {

    public static final Identifier MATCH_WON = id("match_won");
    public static final Identifier CARTRIDGE_PUBLISHED = id("cartridge_published");
    public static final Identifier RECORD_SET = id("record_set");

    /** A tournament ran to its end; the value is how many players entered. Scope: the cartridge id. */
    public static final Identifier TOURNAMENT_FINISHED = id("tournament_finished");

    public static final Identifier FIRST_CARTRIDGE = id("first_cartridge");
    public static final Identifier FIRST_PUBLISHED = id("first_published");
    public static final Identifier FIRST_VERSUS_WIN = id("first_versus_win");
    /** The player set a new top score on any board. */
    public static final Identifier FIRST_RECORD = id("first_record");
    /**
     * The player completed the Insert Coin chapter finale. A lasting record: the finale's reward hook
     * ({@code hook/blank_cartridges}) is closed again once delivered, so it cannot be read later.
     */
    public static final Identifier INSERT_COIN_COMPLETE = id("insert_coin_complete");

    /** The player finished a credited match from an Arena Pad. */
    public static final Identifier FIRST_ARENA_MATCH = id("first_arena_match");
    /** The player won a tournament. */
    public static final Identifier TOURNAMENT_WON = id("tournament_won");

    /** The Exchange's scope string. */
    public static final String EXCHANGE_SCOPE = "exchange";

    static final long[] WIN_RUNGS = {1L, 10L, 100L};
    static final long[] PUBLISHED_RUNGS = {1L, 10L, 50L};
    static final long[] RECORD_RUNGS = {1L, 10L};
    static final long[] ENTRANT_RUNGS = {2L, 4L, 8L, 16L};

    /** Where crossings and gate openings go. */
    public interface Sink {
        void fire(ThresholdEvents.ThresholdCrossing crossing);

        /** @return true if the gate was newly opened */
        boolean openGate(MinecraftServer server, UUID player, Identifier gate);
    }

    /** The real sink: Core's threshold bus (sourced as {@code neroarcade}) and Core's gate store. */
    public static final Sink CORE = new Sink() {
        @Override
        public void fire(ThresholdEvents.ThresholdCrossing crossing) {
            ThresholdEvents.fire(NeroArcadeCommon.MOD_ID, crossing);
        }

        @Override
        public boolean openGate(MinecraftServer server, UUID player, Identifier gate) {
            return server != null && ProgressionGates.open(server, player, gate);
        }
    };

    private static volatile Sink sink = CORE;

    private ArcadeMilestones() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID, path);
    }

    /** Test seam: {@code null} restores {@link #CORE}. */
    public static void setSink(Sink value) {
        sink = value == null ? CORE : value;
    }

    /** Every channel id (the quest-pack test reads it). */
    public static List<Identifier> channels() {
        return List.of(MATCH_WON, CARTRIDGE_PUBLISHED, RECORD_SET, TOURNAMENT_FINISHED);
    }

    /** Every player gate id. */
    public static List<Identifier> gates() {
        return List.of(FIRST_CARTRIDGE, FIRST_PUBLISHED, FIRST_VERSUS_WIN, FIRST_RECORD, INSERT_COIN_COMPLETE,
                FIRST_ARENA_MATCH, TOURNAMENT_WON);
    }

    /** The highest rung at or below {@code count} (at least the first rung). */
    static long rungFor(long count, long[] rungs) {
        long rung = rungs[0];
        for (long candidate : rungs) {
            if (candidate <= count) {
                rung = candidate;
            }
        }
        return rung;
    }

    // --- channels ----------------------------------------------------------------------------------

    /**
     * A match on cartridge {@code cartridgeId}'s board was won; {@code wins} is that board's win count, this one
     * included.
     */
    public static boolean matchWon(String cartridgeId, long wins) {
        return fire(MATCH_WON, cartridgeId, wins, WIN_RUNGS);
    }

    /** A new listing went up; {@code listings} is the Exchange's listing count now. */
    public static boolean cartridgePublished(long listings) {
        return fire(CARTRIDGE_PUBLISHED, EXCHANGE_SCOPE, listings, PUBLISHED_RUNGS);
    }

    /** A new top score on cartridge {@code cartridgeId}'s board; {@code records} counts such records on it. */
    public static boolean recordSet(String cartridgeId, long records) {
        return fire(RECORD_SET, cartridgeId, records, RECORD_RUNGS);
    }

    /** A tournament on cartridge {@code cartridgeId} finished with {@code entrants} players. */
    public static boolean tournamentFinished(String cartridgeId, int entrants) {
        return fire(TOURNAMENT_FINISHED, cartridgeId, entrants, ENTRANT_RUNGS);
    }

    private static boolean fire(Identifier channel, String scope, long value, long[] rungs) {
        if (scope == null || scope.isEmpty() || value < 1) {
            return false;
        }
        sink.fire(new ThresholdEvents.ThresholdCrossing(channel, scope, value, rungFor(value, rungs), true));
        return true;
    }

    // --- gates -------------------------------------------------------------------------------------

    public static boolean firstCartridge(MinecraftServer server, UUID player) {
        return open(server, player, FIRST_CARTRIDGE);
    }

    public static boolean firstPublished(MinecraftServer server, UUID player) {
        return open(server, player, FIRST_PUBLISHED);
    }

    public static boolean firstVersusWin(MinecraftServer server, UUID player) {
        return open(server, player, FIRST_VERSUS_WIN);
    }

    public static boolean firstRecord(MinecraftServer server, UUID player) {
        return open(server, player, FIRST_RECORD);
    }

    public static boolean insertCoinComplete(MinecraftServer server, UUID player) {
        return open(server, player, INSERT_COIN_COMPLETE);
    }

    public static boolean firstArenaMatch(MinecraftServer server, UUID player) {
        return open(server, player, FIRST_ARENA_MATCH);
    }

    public static boolean tournamentWon(MinecraftServer server, UUID player) {
        return open(server, player, TOURNAMENT_WON);
    }

    private static boolean open(MinecraftServer server, UUID player, Identifier gate) {
        if (player == null || Tombstones.isTombstone(player)) {
            return false;
        }
        try {
            return sink.openGate(server, player, gate);
        } catch (RuntimeException e) {
            NeroArcadeCommon.LOGGER.debug("[NeroArcade] gate {} not opened ({})", gate, e.getClass().getSimpleName());
            return false;
        }
    }
}
