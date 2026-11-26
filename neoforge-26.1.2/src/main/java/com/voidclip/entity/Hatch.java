package com.voidclip.entity;

import com.voidclip.VoidConfig;
import com.voidclip.data.TraumaManager;
import com.voidclip.level.BackroomsLevel;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How long each player has been in Level Brick. Stay too long and a minute before the end the Noobs start to look
 * at you; five seconds before, one of them starts to crack. Leaving resets it.
 */
public final class Hatch {
    public static final int WARN = 20 * 60;
    public static final int CRACK = 20 * 5;
    private static final Map<UUID, Integer> TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> CRACKED = ConcurrentHashMap.newKeySet();

    private Hatch() {}

    /** Ticks in Level Brick before something hatches for this player. */
    public static int limit(ServerPlayer p) {
        int base = VoidConfig.COMMON.brickHatchSeconds.get() * 20;
        return Math.max(Math.min(base, 20 * 240), base - TraumaManager.get(p).stacks * 20 * 40);
    }

    public static boolean uneasy(ServerPlayer p) {
        Integer t = TICKS.get(p.getUUID());
        return t != null && t >= limit(p) - WARN;
    }

    public static void tick(ServerPlayer p) {
        if (!BackroomsLevel.isBackrooms(p.level()) || BackroomsLevel.at(p.getX()) != BackroomsLevel.LEVEL_BRICK
                || !BackroomsMonster.targetable(p)) {
            clear(p.getUUID());
            return;
        }
        step(p);
    }

    /** One tick of the clock, wherever the player is. Public so the GameTests can run it outside the backrooms. */
    public static void step(ServerPlayer p) {
        int t = TICKS.merge(p.getUUID(), 1, Integer::sum);
        int limit = limit(p);
        if (t >= limit) {
            TICKS.put(p.getUUID(), 0); // and the clock starts again
            CRACKED.remove(p.getUUID());
        } else if (t >= limit - CRACK && CRACKED.add(p.getUUID())) {
            Noob egg = pick(p);
            if (egg != null) {
                egg.startCracking(p, Math.max(1, limit - t));
            } else {
                CRACKED.remove(p.getUUID());
                TICKS.put(p.getUUID(), limit - CRACK - 20 * 20); // nobody near enough. Soon.
            }
        }
    }

    public static void set(ServerPlayer p, int ticks) {
        TICKS.put(p.getUUID(), ticks);
        CRACKED.remove(p.getUUID());
    }

    public static void clear(UUID player) {
        TICKS.remove(player);
        CRACKED.remove(player);
    }

    @Nullable
    private static Noob pick(ServerPlayer p) {
        List<Noob> near = p.level().getEntitiesOfClass(Noob.class, p.getBoundingBox().inflate(48), n -> !n.cracking());
        if (near.isEmpty()) return null;
        return near.get(p.getRandom().nextInt(near.size()));
    }
}
