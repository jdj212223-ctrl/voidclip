package com.voidclip.noclip;

import com.voidclip.VoidConfig;
import com.voidclip.data.TraumaManager;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.network.NoclipPayload;
import com.voidclip.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server half of the noclip sequence. Timings mirror {@code NoclipClient}:
 * glitch/spin until the thud, black, teleport while black, then the slow stand-up.
 */
public final class NoclipManager {
    public static final int THUD_TICK = 30;
    public static final int TELEPORT_TICK = 38;
    public static final int END_TICK = 150;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private NoclipManager() {}

    private static final class Session {
        final BackroomsLevel dest;
        Vec3 anchor;
        int ticks;

        Session(BackroomsLevel dest, Vec3 anchor) {
            this.dest = dest;
            this.anchor = anchor;
        }
    }

    public static boolean active(Player player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** One level deeper. Never back up. */
    public static BackroomsLevel destination(ServerPlayer player) {
        if (!BackroomsLevel.isBackrooms(player.level())) return BackroomsLevel.LEVEL_0;
        BackroomsLevel here = BackroomsLevel.at(player.getX());
        if (here == BackroomsLevel.HUB) {
            int deepest = TraumaManager.get(player).depth;
            return BackroomsLevel.CHAIN.get(Math.max(0, Math.min(deepest + 1, BackroomsLevel.CHAIN.size() - 1)));
        }
        // Very rarely, out of Level 0, you land somewhere with balloons.
        if (here == BackroomsLevel.LEVEL_0 && player.getRandom().nextDouble() < VoidConfig.COMMON.levelFunChance.get()) {
            return BackroomsLevel.LEVEL_FUN;
        }
        // And out of Level 0.2, sometimes, into a game nobody plays any more.
        if (here == BackroomsLevel.LEVEL_0_2 && player.getRandom().nextDouble() < VoidConfig.COMMON.levelBrickChance.get()) {
            return BackroomsLevel.LEVEL_BRICK;
        }
        return here.next();
    }

    public static void start(ServerPlayer player, BackroomsLevel dest) {
        if (active(player)) return;
        SESSIONS.put(player.getUUID(), new Session(dest, player.position()));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new NoclipPayload(player.getId()));
        // Everyone else hears it from outside. The player hears their own, locally, in the right order.
        player.level().playSound(player, player.blockPosition(), ModSounds.NOCLIP_GLITCH.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    public static void tick(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) return;
        s.ticks++;
        hold(player, s.anchor);
        if (s.ticks == THUD_TICK) {
            player.level().playSound(player, player.blockPosition(), ModSounds.NOCLIP_THUD.get(), SoundSource.PLAYERS, 2f, 1f);
        } else if (s.ticks == TELEPORT_TICK) {
            BackroomsTeleporter.sendTo(player, s.dest);
            s.anchor = player.position();
        } else if (s.ticks >= END_TICK) {
            SESSIONS.remove(player.getUUID());
            NoclipTracker.cooldown(player);
        }
    }

    public static void hold(ServerPlayer player, Vec3 anchor) {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (player.position().distanceToSqr(anchor) > 0.04) {
            player.connection.teleport(anchor.x, anchor.y, anchor.z, player.getYRot(), player.getXRot());
        }
    }

    public static void clear(Player player) {
        SESSIONS.remove(player.getUUID());
    }
}
