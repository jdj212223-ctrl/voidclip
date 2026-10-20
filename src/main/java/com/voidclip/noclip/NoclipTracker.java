package com.voidclip.noclip;

import com.voidclip.VoidConfig;
import com.voidclip.entity.GrabManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Watches for the moments reality gets thin: a step, a long sprint, too long standing still, swimming. */
public final class NoclipTracker {
    private static final Map<UUID, State> STATES = new HashMap<>();

    private NoclipTracker() {}

    private static final class State {
        BlockPos last;
        int sprint, still, cooldown;
    }

    public static void tick(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        if (player.isCreative() && !VoidConfig.COMMON.creativeNoclip.get()) return;
        if (NoclipManager.active(player) || GrabManager.isGrabbed(player)) return;

        State s = STATES.computeIfAbsent(player.getUUID(), u -> new State());
        BlockPos pos = player.blockPosition();
        if (s.last == null) s.last = pos;
        if (s.cooldown > 0) {
            s.cooldown--;
            s.last = pos;
            return;
        }

        VoidConfig.Common c = VoidConfig.COMMON;
        RandomSource r = player.getRandom();
        boolean trigger = false;
        if (!pos.equals(s.last)) {
            s.last = pos;
            s.still = 0;
            if (r.nextDouble() < c.blockTransitionChance.get()) trigger = true;
        } else {
            s.still++;
        }
        s.sprint = player.isSprinting() ? s.sprint + 1 : Math.max(0, s.sprint - 3);
        if (s.sprint > c.sprintTicks.get() && r.nextInt(400) == 0) trigger = true;
        if (s.still > c.stillTicks.get() && r.nextInt(600) == 0) trigger = true;
        if ((player.isSwimming() || (player.isInWater() && !player.onGround())) && r.nextDouble() < c.swimChancePerTick.get()) {
            trigger = true;
        }
        if (trigger) {
            s.sprint = 0;
            s.still = 0;
            s.cooldown = Integer.MAX_VALUE; // reset by the manager when the sequence ends
            NoclipManager.start(player, NoclipManager.destination(player));
        }
    }

    public static void cooldown(ServerPlayer player) {
        STATES.computeIfAbsent(player.getUUID(), u -> new State()).cooldown = VoidConfig.COMMON.noclipCooldown.get();
    }

    public static void clear(Player player) {
        STATES.remove(player.getUUID());
    }
}
