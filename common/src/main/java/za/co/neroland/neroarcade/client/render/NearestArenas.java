package za.co.neroland.neroarcade.client.render;

import java.util.HashMap;
import java.util.Map;

/**
 * Picks the arenas this client draws standing up: the nearest {@link RenderPlan#ARENAS_STANDING} of those on screen
 * in the last ticks. Each renderer offers its own distance every frame, so nobody needs a list of projectors.
 */
final class NearestArenas {

    private static final int REMEMBER_TICKS = 4;

    private record Offer(double distanceSq, long tick) {
    }

    private final Map<Long, Offer> offers = new HashMap<>();

    /** Records {@code key}'s distance and says whether it is among the nearest. Ties go to the lower key. */
    boolean offer(long key, double distanceSq, long now) {
        offers.values().removeIf(o -> now - o.tick() > REMEMBER_TICKS || o.tick() > now);
        offers.put(key, new Offer(distanceSq, now));
        int nearer = 0;
        for (Map.Entry<Long, Offer> e : offers.entrySet()) {
            double other = e.getValue().distanceSq();
            if (other < distanceSq || other == distanceSq && e.getKey() < key) {
                nearer++;
            }
        }
        return nearer < RenderPlan.ARENAS_STANDING;
    }

    void clear() {
        offers.clear();
    }
}
