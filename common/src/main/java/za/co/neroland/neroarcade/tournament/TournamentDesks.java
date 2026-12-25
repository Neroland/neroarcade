package za.co.neroland.neroarcade.tournament;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.bus.BusRegistry;
import za.co.neroland.neroarcade.bus.BusTopology;
import za.co.neroland.neroarcade.data.NeroArcadeData;
import za.co.neroland.neroarcade.progression.ArcadeMatchEnds;

/**
 * The way from a bus to its Tournament Desk, and the eraser over every loaded desk. Entrants live only in a desk's
 * memory, so an erased player is taken out of a running tournament and nothing on disk needs changing.
 */
public final class TournamentDesks {

    /** What the eraser needs from a desk (the block entity, or a test stand-in). */
    public interface EntrantHolder {
        /** Takes {@code player} out. @return true if they were in it */
        boolean forget(UUID player);

        boolean holds(UUID player);
    }

    private static final long OFF_THREAD_WAIT_SECONDS = 30;
    private static final Set<EntrantHolder> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    public static final NeroArcadeData.StoreEraser ERASER = new NeroArcadeData.StoreEraser() {
        @Override
        public String name() {
            return "tournaments";
        }

        @Override
        public void erase(MinecraftServer server, UUID player) {
            if (player == null) {
                return;
            }
            if (server != null && !server.isSameThread()) {
                CompletableFuture.runAsync(() -> forget(player), server)
                        .orTimeout(OFF_THREAD_WAIT_SECONDS, TimeUnit.SECONDS).join();
            } else {
                forget(player);
            }
        }

        @Override
        public void backupNow(MinecraftServer server) {
            // memory only: nothing is saved
        }
    };

    private TournamentDesks() {
    }

    /** Common init: the eraser and the match results. */
    public static void init() {
        NeroArcadeData.addStore(ERASER);
        ArcadeMatchEnds.addHook((level, end) -> {
            BusRegistry buses = BusRegistry.SERVER;
            String dimension = dimension(level);
            TournamentDeskBlockEntity desk = desk(level, buses.busOf(dimension, end.hostPos().asLong()));
            if (desk != null) {
                desk.onMatchEnd(level, end);
            }
        });
    }

    public static synchronized void add(EntrantHolder desk) {
        LOADED.add(desk);
    }

    public static synchronized void remove(EntrantHolder desk) {
        LOADED.remove(desk);
    }

    public static synchronized void clear() {
        LOADED.clear();
    }

    private static synchronized List<EntrantHolder> loaded() {
        return List.copyOf(LOADED);
    }

    public static void forget(UUID player) {
        loaded().forEach(desk -> desk.forget(player));
    }

    /** Whether any loaded desk knows {@code player}. */
    public static boolean holds(UUID player) {
        return loaded().stream().anyMatch(desk -> desk.holds(player));
    }

    /** The loaded desks whose tournament {@code player} signed up for. */
    public static List<TournamentDeskBlockEntity> enteredBy(UUID player) {
        return loaded().stream().filter(TournamentDeskBlockEntity.class::isInstance)
                .map(TournamentDeskBlockEntity.class::cast)
                .filter(desk -> desk.tournament() != null && desk.tournament().numberOf(player) > 0).toList();
    }

    private static String dimension(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    /** The desk cabled to a bus, or null. */
    public static @Nullable TournamentDeskBlockEntity desk(@Nullable ServerLevel level, long busId) {
        BusTopology bus = level == null || busId == 0 ? null : BusRegistry.SERVER.get(dimension(level), busId);
        if (bus == null) {
            return null;
        }
        for (BlockPos pos : bus.desks()) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TournamentDeskBlockEntity desk) {
                return desk;
            }
        }
        return null;
    }

    /** Whether a tournament (sign-up included) holds this bus. */
    public static boolean running(@Nullable ServerLevel level, long busId) {
        TournamentDeskBlockEntity desk = desk(level, busId);
        return desk != null && desk.busy();
    }

    /** Whether {@code player} may take a seat on this bus now. */
    public static boolean mayPlay(@Nullable ServerLevel level, long busId, UUID player) {
        TournamentDeskBlockEntity desk = desk(level, busId);
        return desk == null || desk.mayPlay(player);
    }
}
