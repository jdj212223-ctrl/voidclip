package com.voidclip.client;

import com.voidclip.client.sound.EchoSoundInstance;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * The noclip sequence, seen from inside.
 * 0-30   your skin glitches through the geometry, a leg goes first, you spin both ways at once
 * 30     THUD. black.
 * 30-112 darkness. the thud echoes, fainter each time.
 * 112-150 you are getting up off a carpet you have never seen before.
 */
public final class NoclipClient {
    public static final int THUD = 30;
    public static final int RISE = 112;
    public static final int END = 150;
    private static final int[] ECHOES = {46, 63, 82, 101};

    private static int self = -1;
    private static int blackout;
    private static int blackoutTotal;
    /** Other players mid-noclip: entity id to client tick it started. */
    private static final Map<Integer, Long> OTHERS = new HashMap<>();

    private NoclipClient() {}

    public static void start(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) {
            self = 0;
            relative(ModSounds.NOCLIP_GLITCH.get().getLocation(), 1f, 1f);
        }
        OTHERS.put(entityId, ClientState.clientTicks);
    }

    public static void blackout(int ticks) {
        blackout = blackoutTotal = ticks;
    }

    public static boolean active() {
        return self >= 0;
    }

    public static void tick() {
        if (blackout > 0) blackout--;
        OTHERS.values().removeIf(start -> ClientState.clientTicks - start > THUD);
        if (self < 0) return;
        self++;
        if (self == THUD) relative(ModSounds.NOCLIP_THUD.get().getLocation(), 1f, 1f);
        for (int i = 0; i < ECHOES.length; i++) {
            if (self == ECHOES[i]) {
                relative(ModSounds.NOCLIP_THUD.get().getLocation(), 0.55f / (i + 1), 0.97f - i * 0.03f);
            }
        }
        if (self == RISE) relative(ModSounds.NOCLIP_STANDUP.get().getLocation(), 0.7f, 1f);
        if (self >= END) self = -1;
    }

    private static void relative(net.minecraft.resources.ResourceLocation loc, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new EchoSoundInstance(loc, SoundSource.PLAYERS, volume, pitch,
                0, 0, 0, SoundInstance.Attenuation.NONE, true));
    }

    private static float t(float partial) {
        return self + partial;
    }

    /** Applied to the camera after vanilla positions it. */
    public static double cameraYOffset(float partial) {
        if (self < 0) return 0;
        float t = t(partial);
        if (t < THUD) {
            float k = t / THUD;
            return -0.75 * k * k + Math.sin(t * 2.7) * 0.03 * k;
        }
        if (t < RISE) return -1.4;
        float k = Mth.clamp((t - RISE) / (END - RISE), 0f, 1f);
        float ease = 1 - (1 - k) * (1 - k) * (1 - k);
        return -1.4 * (1 - ease);
    }

    public static float blackAlpha(float partial) {
        float a = 0;
        if (self >= 0) {
            float t = t(partial);
            if (t >= THUD && t < RISE - 4) a = 1;
            else if (t >= RISE - 4 && t < RISE + 14) a = 1 - (t - (RISE - 4)) / 18f;
        }
        if (blackout > 0) {
            float b = blackout < 10 ? blackout / 10f : 1f;
            a = Math.max(a, b);
        }
        return Mth.clamp(a, 0, 1);
    }

    /** {yawAdd, pitchAdd, rollAdd} for the local camera. */
    public static float[] cameraAngles(float partial) {
        if (self < 0) return null;
        float t = t(partial);
        if (t < THUD) {
            float k = t / THUD;
            float spin = k * k * 540f;
            // Spinning one way and the other way at once: yaw goes clockwise while roll goes counter.
            float jitter = (float) (Math.sin(t * 9.1) * 6 * k);
            return new float[]{spin + jitter, (float) Math.sin(t * 5.3) * 8 * k, -spin * 0.6f - jitter};
        }
        if (t >= RISE) {
            float k = Mth.clamp((t - RISE) / (END - RISE), 0f, 1f);
            float left = 1 - k;
            return new float[]{0, 55 * left * left, 14 * left * (float) Math.sin(t * 0.4)};
        }
        return new float[]{0, 60, 0};
    }

    /** Spin in degrees for a player body, or NaN if they aren't mid-noclip. */
    public static float bodySpin(int entityId, float partial) {
        Long start = OTHERS.get(entityId);
        if (start == null) return Float.NaN;
        float t = ClientState.clientTicks - start + partial;
        if (t > THUD) return Float.NaN;
        float k = t / THUD;
        return k * k * 720f;
    }

    public static float bodySink(int entityId, float partial) {
        Long start = OTHERS.get(entityId);
        if (start == null) return 0;
        float k = Mth.clamp((ClientState.clientTicks - start + partial) / THUD, 0, 1);
        return k * k * 1.2f;
    }

    public static void reset() {
        self = -1;
        blackout = 0;
        OTHERS.clear();
    }
}
