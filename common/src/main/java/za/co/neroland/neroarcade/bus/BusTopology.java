package za.co.neroland.neroarcade.bus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;

import net.minecraft.core.BlockPos;

/**
 * One Link Bus as discovery found it (003 §3.2): a breadth-first walk from the hub through Link Cable blocks that
 * collects adjacent cabinets (lower halves), Arena Pads, Marquee Screens, a Holo-Projector and a Tournament Desk. Pure — the world is a {@link BusWorld} — so the
 * limits are unit-tested.
 *
 * <ul>
 *   <li><b>≤ {@value #MAX_CABLES} cables</b>: the next one is not walked (it stays dark); enough to run
 *       from the middle of the largest arena to its edge.</li>
 *   <li><b>≤ {@value #MAX_CABINETS} cabinets</b>: a 5th goes to {@link #overflow} ("BUS FULL").</li>
 *   <li><b>One bus per cabinet</b>: a cabinet another bus already holds goes to {@link #conflicts} and is
 *       skipped.</li>
 *   <li>Another hub is never walked into, so two hubs never merge; every position is visited once, so cable loops
 *       end. Neighbours are scanned in a fixed order (down, up, north, south, west, east): discovery order is
 *       deterministic, and it is the seat order.</li>
 * </ul>
 *
 * @param busId     the hub's {@code BlockPos.asLong()} — stable, needs no saved data
 * @param cabinets  the seat blocks in discovery order: cabinets' lower halves and Arena Pads (a pad never hosts)
 * @param marquees  marquee screens, discovery order (≤ {@value #MAX_MARQUEES})
 * @param cables    cable positions walked
 * @param overflow  cabinets past the cap
 * @param conflicts cabinets claimed by another bus
 * @param projectors Holo-Projectors (≤ {@value #MAX_PROJECTORS})
 * @param desks     Tournament Desks (≤ {@value #MAX_DESKS})
 */
public record BusTopology(long busId, BlockPos busPos, List<BlockPos> cabinets, List<BlockPos> marquees,
        List<BlockPos> cables, List<BlockPos> overflow, List<BlockPos> conflicts,
        List<BlockPos> projectors, List<BlockPos> desks) {

    public static final int MAX_CABLES = 48;
    public static final int MAX_CABINETS = 4;
    public static final int MAX_MARQUEES = 4;
    public static final int MAX_PROJECTORS = 1;
    public static final int MAX_DESKS = 1;

    /** Neighbour offsets in {@code Direction} order: down, up, north, south, west, east. */
    private static final int[][] OFFSETS = {
        {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}
    };

    public BusTopology {
        busPos = busPos.immutable();
        cabinets = List.copyOf(cabinets);
        marquees = List.copyOf(marquees);
        cables = List.copyOf(cables);
        overflow = List.copyOf(overflow);
        conflicts = List.copyOf(conflicts);
        projectors = List.copyOf(projectors);
        desks = List.copyOf(desks);
    }

    /** A bus without a projector or a desk. */
    public BusTopology(long busId, BlockPos busPos, List<BlockPos> cabinets, List<BlockPos> marquees,
            List<BlockPos> cables, List<BlockPos> overflow, List<BlockPos> conflicts) {
        this(busId, busPos, cabinets, marquees, cables, overflow, conflicts, List.of(), List.of());
    }

    /** An empty bus (multiplayer disabled, or nothing attached). */
    public static BusTopology empty(BlockPos hub) {
        return new BusTopology(hub.asLong(), hub, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    /**
     * Walks from {@code hub}.
     *
     * @param claimedElsewhere true for a cabinet or marquee position another bus already holds
     */
    /**
     * The {@code multiplayer.enabled} kill switch (003 §13): off = an empty bus (every cabinet plays solo) and the
     * world is never walked.
     */
    public static BusTopology discoverIf(boolean multiplayerEnabled, BlockPos hub,
            java.util.function.Supplier<BusTopology> discover) {
        return multiplayerEnabled ? discover.get() : empty(hub);
    }

    public static BusTopology discover(BusWorld world, BlockPos hub, LongPredicate claimedElsewhere) {
        BlockPos origin = hub.immutable();
        List<BlockPos> cabinets = new ArrayList<>();
        List<BlockPos> marquees = new ArrayList<>();
        List<BlockPos> cables = new ArrayList<>();
        List<BlockPos> overflow = new ArrayList<>();
        List<BlockPos> conflicts = new ArrayList<>();
        List<BlockPos> projectors = new ArrayList<>();
        List<BlockPos> desks = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin.asLong());
        queue.add(origin);
        while (!queue.isEmpty()) {
            BlockPos at = queue.removeFirst();
            for (int[] o : OFFSETS) {
                BlockPos next = at.offset(o[0], o[1], o[2]);
                if (!visited.add(next.asLong())) {
                    continue;
                }
                switch (world.nodeAt(next)) {
                    case CABLE -> {
                        if (cables.size() < MAX_CABLES) {
                            cables.add(next);
                            queue.addLast(next);
                        }
                    }
                    case CABINET, PAD -> {
                        if (claimedElsewhere != null && claimedElsewhere.test(next.asLong())) {
                            conflicts.add(next);
                        } else if (cabinets.size() < MAX_CABINETS) {
                            cabinets.add(next);
                        } else {
                            overflow.add(next);
                        }
                    }
                    case MARQUEE -> {
                        boolean taken = claimedElsewhere != null && claimedElsewhere.test(next.asLong());
                        if (!taken && marquees.size() < MAX_MARQUEES) {
                            marquees.add(next);
                        }
                    }
                    case PROJECTOR -> collect(projectors, next, MAX_PROJECTORS, claimedElsewhere);
                    case DESK -> collect(desks, next, MAX_DESKS, claimedElsewhere);
                    default -> {
                        // NONE and other hubs end the walk here
                    }
                }
            }
        }
        return new BusTopology(origin.asLong(), origin, cabinets, marquees, cables, overflow, conflicts,
                projectors, desks);
    }

    private static void collect(List<BlockPos> into, BlockPos pos, int cap, LongPredicate claimedElsewhere) {
        if (into.size() < cap && (claimedElsewhere == null || !claimedElsewhere.test(pos.asLong()))) {
            into.add(pos);
        }
    }

    /** Every block only one bus may hold: seat blocks, marquees, the projector and the desk. */
    public List<BlockPos> claimed() {
        List<BlockPos> out = new ArrayList<>(cabinets);
        out.addAll(marquees);
        out.addAll(projectors);
        out.addAll(desks);
        return out;
    }

    /** Every position this bus holds (hub, cables, cabinets, marquees) as packed longs. */
    public Set<Long> members() {
        Set<Long> out = new LinkedHashSet<>();
        out.add(busId);
        cables.forEach(p -> out.add(p.asLong()));
        claimed().forEach(p -> out.add(p.asLong()));
        return out;
    }

    /**
     * The same walk with the cabinet cap applied to {@code incumbents} first (review 003b F1): a cabinet placed
     * nearer the hub than the bus's existing members joins only if there is room, and never pushes a member into
     * {@link #overflow}. Both lists keep discovery order. Pure.
     */
    public BusTopology keeping(List<BlockPos> incumbents) {
        if (overflow.isEmpty() || incumbents.isEmpty()) {
            return this;
        }
        List<BlockPos> all = new ArrayList<>(cabinets);
        all.addAll(overflow);
        Set<BlockPos> chosen = new HashSet<>();
        for (BlockPos p : all) {
            if (chosen.size() < MAX_CABINETS && incumbents.contains(p)) {
                chosen.add(p);
            }
        }
        for (BlockPos p : all) {
            if (chosen.size() < MAX_CABINETS) {
                chosen.add(p);
            }
        }
        List<BlockPos> in = new ArrayList<>();
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : all) {
            (chosen.contains(p) ? in : out).add(p);
        }
        return new BusTopology(busId, busPos, in, marquees, cables, out, conflicts, projectors, desks);
    }

    /** The cabinet's index on this bus, or -1. */
    public int indexOf(BlockPos cabinet) {
        return cabinets.indexOf(cabinet);
    }
}
