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
    public interface Voice {
        /** Play back a little of this player's recent speech from the stealer. False if there isn't enough. */
        boolean speak(SkinStealer from, UUID victim);

        /** Drop everything held for this player. */
        void forget(UUID player);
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

    public static boolean speak(SkinStealer from, UUID victim) {
        Voice v = voice;
        return v != null && allowed(victim) && v.speak(from, victim);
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
