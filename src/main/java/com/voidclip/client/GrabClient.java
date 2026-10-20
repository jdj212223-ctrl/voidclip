package com.voidclip.client;

import com.voidclip.client.sound.EchoSoundInstance;
import com.voidclip.network.GrabPayload;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

public final class GrabClient {
    public static boolean active;
    public static float progress;
    public static int ticksLeft;
    public static int ticks;
    /** Ticks of black after being taken. */
    public static int taken;
    /** Flash of relief after getting away. */
    public static int escaped;

    private GrabClient() {}

    public static void update(GrabPayload p) {
        switch (p.outcome()) {
            case GrabPayload.ONGOING -> {
                if (!active) ticks = 0;
                active = true;
                progress = p.progress();
                ticksLeft = p.ticksLeft();
            }
            case GrabPayload.ESCAPED -> {
                active = false;
                escaped = 20;
            }
            default -> {
                active = false;
                taken = 60;
            }
        }
    }

    public static void tick() {
        if (taken > 0) taken--;
        if (escaped > 0) escaped--;
        if (!active) return;
        ticks++;
        if (ticks % 14 == 0) {
            Minecraft.getInstance().getSoundManager().play(new EchoSoundInstance(ModSounds.HEARTBEAT.get().getLocation(),
                    SoundSource.PLAYERS, 0.9f, 1f + Math.min(0.5f, ticks / 200f), 0, 0, 0, SoundInstance.Attenuation.NONE, true));
        }
    }

    public static void reset() {
        active = false;
        taken = 0;
        escaped = 0;
    }
}
