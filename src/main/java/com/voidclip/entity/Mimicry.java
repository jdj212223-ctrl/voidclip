package com.voidclip.entity;

import com.voidclip.VoidConfig;
import com.voidclip.registry.ModAttachments;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Skin-Stealer's borrowed voice, without a hard dependency on Simple Voice Chat. The voice plugin installs
 * itself here when SVC loads it; without SVC nothing is installed and Skin-Stealers stay silent.
 *
 * Privacy: what the plugin keeps is a few seconds of a player's decoded voice, in memory only, never on disk or in
 * a log, dropped when they disconnect or leave the backrooms. Server owners turn it off with skinStealerVoiceMimic;
 * any player turns it off for their own voice with /voidclip voicemimic off.
 */
public final class Mimicry {
    /** Why it's talking. Each picks a different phrase and says it differently. */
    public enum Moment {
        /** Close by, being looked at: small talk. */
        NEAR,
        /** You just said something. It says something back, in your voice. */
        ANSWER,
        /** From around a corner, out of sight: calling you over. */
        CALL,
        /** You hit it. It yelps the way you'd yelp. */
        HURT,
        /** It stops pretending. The voice goes with it. */
        REVEAL
    }

    public interface Voice {
        /** Play back one of this player's recent phrases from the stealer. False if there's nothing to say. */
        boolean speak(SkinStealer from, UUID victim, Moment moment);

        /** When this player last finished saying something (System.currentTimeMillis), or 0. */
        long lastPhraseEnded(UUID player);

        /** Whether they're talking right now. It won't talk over them. */
        boolean speaking(UUID player);

        /** Drop everything held for this player. */
        void forget(UUID player);

        /** How many phrases are held for them. */
        int phrases(UUID player);

        /** Debug: hold this synthetic audio as if they'd said it. Never fed real recordings. */
        void inject(UUID player, short[] pcm);
    }

    @Nullable
    private static volatile Voice voice;
    private static final Set<UUID> OPTED_OUT = ConcurrentHashMap.newKeySet();

    private Mimicry() {}

    public static void install(Voice v) {
        voice = v;
    }

    /** Whether this player's voice may be held at all. Called from the voice chat thread. */
    public static boolean allowed(UUID player) {
        return VoidConfig.COMMON.skinStealerVoiceMimic.get() && !OPTED_OUT.contains(player);
    }

    public static boolean speak(SkinStealer from, UUID victim, Moment moment) {
        Voice v = voice;
        return v != null && allowed(victim) && !v.speaking(victim) && v.speak(from, victim, moment);
    }

    public static long lastPhraseEnded(UUID player) {
        Voice v = voice;
        return v == null ? 0 : v.lastPhraseEnded(player);
    }

    public static boolean available() {
        return voice != null;
    }

    public static int phrases(UUID player) {
        Voice v = voice;
        return v == null ? 0 : v.phrases(player);
    }

    /** Debug only: feeds synthetic speech in, so the whole path can be tried without a microphone. */
    public static boolean inject(UUID player, short[] pcm) {
        Voice v = voice;
        if (v == null || !allowed(player)) return false;
        v.inject(player, pcm);
        return true;
    }

    public static void forget(UUID player) {
        Voice v = voice;
        if (v != null) v.forget(player);
    }

    public static boolean optedOut(ServerPlayer player) {
        return player.getData(ModAttachments.VOICE_MIMIC_OPT_OUT);
    }

    public static void setOptedOut(ServerPlayer player, boolean out) {
        player.setData(ModAttachments.VOICE_MIMIC_OPT_OUT, out);
        loaded(player);
    }

    /** Mirror the saved choice into the set the voice thread reads. */
    public static void loaded(ServerPlayer player) {
        if (optedOut(player)) {
            OPTED_OUT.add(player.getUUID());
            forget(player.getUUID());
        } else {
            OPTED_OUT.remove(player.getUUID());
        }
    }

    public static void loggedOut(UUID player) {
        forget(player);
        OPTED_OUT.remove(player);
    }
}
