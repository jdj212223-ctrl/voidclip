package com.voidclip.entity;

import com.voidclip.advancement.VoidTrigger;
import com.voidclip.data.TraumaManager;
import com.voidclip.network.GrabPayload;
import com.voidclip.network.Net;
import com.voidclip.noclip.NoclipManager;
import com.voidclip.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Held in place. Struggle (jump, repeatedly) or be taken. */
public final class GrabManager {
    private static final Map<UUID, Grab> GRABS = new HashMap<>();

    private GrabManager() {}

    private static final class Grab {
        final int grabberId;
        final Vec3 anchor;
        final float gain;
        final int duration;
        int ticks;
        float progress;
        int lastPress = -100;

        Grab(int grabberId, Vec3 anchor, float gain, int duration) {
            this.grabberId = grabberId;
            this.anchor = anchor;
            this.gain = gain;
            this.duration = duration;
        }
    }

    public static boolean isGrabbed(Player p) {
        return GRABS.containsKey(p.getUUID());
    }

    public static boolean isGrabbedBy(Player p, Entity e) {
        Grab g = GRABS.get(p.getUUID());
        return g != null && g.grabberId == e.getId();
    }

    /**
     * @param gain     struggle progress per jump press (decays constantly)
     * @param duration ticks before the player is taken
     */
    public static boolean start(ServerPlayer p, BackroomsMonster grabber, float gain, int duration) {
        if (isGrabbed(p) || NoclipManager.active(p) || !BackroomsMonster.targetable(p)) return false;
        Grab g = new Grab(grabber.getId(), p.position(), gain, duration);
        GRABS.put(p.getUUID(), g);
        TraumaManager.add(p, 1);
        VoidTrigger.fire(p, VoidTrigger.IT_SAW_YOU_BACK);
        p.level().playSound(null, p.blockPosition(), ModSounds.BACTERIA_GRAB.get(), SoundSource.HOSTILE, 1.5f, 1f);
        send(p, g, GrabPayload.ONGOING);
        return true;
    }

    public static void struggle(ServerPlayer p) {
        Grab g = GRABS.get(p.getUUID());
        if (g == null || p.tickCount - g.lastPress < 2) return;
        g.lastPress = p.tickCount;
        g.progress = Math.min(1f, g.progress + g.gain);
    }

    public static void tick(ServerPlayer p) {
        Grab g = GRABS.get(p.getUUID());
        if (g == null) return;
        g.ticks++;
        Entity e = p.level().getEntity(g.grabberId);
        if (!(e instanceof BackroomsMonster grabber) || !grabber.isAlive() || !p.isAlive()) {
            GRABS.remove(p.getUUID());
            send(p, g, GrabPayload.ESCAPED);
            return;
        }
        NoclipManager.hold(p, g.anchor);
        // A full bar is a way out. Check it before the grip tightens again, or full is never quite full.
        if (g.progress >= 1f) {
            GRABS.remove(p.getUUID());
            send(p, g, GrabPayload.ESCAPED);
            VoidTrigger.fire(p, VoidTrigger.GOT_AWAY);
            grabber.onGrabEscaped(p);
            return;
        }
        g.progress = Math.max(0f, g.progress - 0.007f);
        if (g.ticks % 24 == 0) {
            p.level().playSound(null, p.blockPosition(), ModSounds.BACTERIA_RIP.get(), SoundSource.HOSTILE, 1f, 0.9f + p.getRandom().nextFloat() * 0.2f);
        }
        if (g.ticks >= g.duration) {
            GRABS.remove(p.getUUID());
            send(p, g, GrabPayload.TAKEN);
            grabber.onGrabTaken(p);
            return;
        }
        if (g.ticks % 2 == 0) send(p, g, GrabPayload.ONGOING);
    }

    private static void send(ServerPlayer p, Grab g, int outcome) {
        Net.send(p, new GrabPayload(g.grabberId, g.progress, g.duration - g.ticks, outcome));
    }

    public static void clear(Player p) {
        GRABS.remove(p.getUUID());
    }
}
