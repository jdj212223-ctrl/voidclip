package com.voidclip.entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Noises players make that the world can't see: their voice, mostly.
 * Written from the voice chat thread, read from the server thread.
 */
public final class NoiseTracker {
    private record Noise(long at, double radius) {}

    private static final Map<UUID, Noise> NOISES = new ConcurrentHashMap<>();

    private NoiseTracker() {}

    public static void mark(UUID player, double radius) {
        NOISES.put(player, new Noise(System.currentTimeMillis(), radius));
    }

    /** Radius of the loudest recent noise, or 0. */
    public static double recent(UUID player) {
        Noise n = NOISES.get(player);
        if (n == null || System.currentTimeMillis() - n.at > 2000) return 0;
        return n.radius;
    }
}
