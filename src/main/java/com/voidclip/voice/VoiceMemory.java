package com.voidclip.voice;

import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The last few seconds of what each player said inside, for Skin-Stealers to borrow.
 * Memory only. Never written anywhere, never logged. Capped at {@link #SECONDS}; silence isn't kept,
 * so it holds speech and nothing else. Zeroed and dropped the moment the player leaves or opts out.
 */
final class VoiceMemory {
    static final int RATE = 48000;
    static final int SECONDS = 10;
    private static final int CAP = RATE * SECONDS;
    /** Frames quieter than this (RMS, 16-bit) are breath and room noise, not words. */
    private static final double SPEECH_RMS = 500;

    private static final class Ring {
        final OpusDecoder decoder;
        final short[] pcm = new short[CAP];
        int write;
        int filled;

        Ring(OpusDecoder decoder) {
            this.decoder = decoder;
        }
    }

    private final VoicechatServerApi api;
    private final Map<UUID, Ring> rings = new ConcurrentHashMap<>();

    VoiceMemory(VoicechatServerApi api) {
        this.api = api;
    }

    /** Voice chat thread. */
    void hear(UUID player, byte[] opus) {
        Ring r = rings.computeIfAbsent(player, u -> new Ring(api.createDecoder()));
        short[] frame;
        synchronized (r) {
            if (r.decoder.isClosed()) return;
            frame = r.decoder.decode(opus);
            if (frame == null || frame.length == 0 || rms(frame) < SPEECH_RMS) return;
            for (short s : frame) {
                r.pcm[r.write] = s;
                r.write = (r.write + 1) % CAP;
            }
            r.filled = Math.min(CAP, r.filled + frame.length);
        }
    }

    /**
     * A copy of up to {@code seconds} of recent speech, from a random point in what's held,
     * or null if there isn't at least {@code minSeconds}.
     */
    short[] recall(UUID player, double minSeconds, double seconds) {
        Ring r = rings.get(player);
        if (r == null) return null;
        synchronized (r) {
            int min = (int) (minSeconds * RATE);
            if (r.filled < min) return null;
            int len = Math.min(r.filled, (int) (seconds * RATE));
            int oldest = Math.floorMod(r.write - r.filled, CAP);
            int slack = r.filled - len;
            int start = (oldest + (slack > 0 ? ThreadLocalRandom.current().nextInt(slack + 1) : 0)) % CAP;
            short[] out = new short[len];
            for (int i = 0; i < len; i++) out[i] = r.pcm[(start + i) % CAP];
            return out;
        }
    }

    void forget(UUID player) {
        Ring r = rings.remove(player);
        if (r == null) return;
        synchronized (r) {
            Arrays.fill(r.pcm, (short) 0);
            r.filled = 0;
            r.decoder.close();
        }
    }

    void clear() {
        for (UUID id : rings.keySet()) forget(id);
    }

    private static double rms(short[] f) {
        double sum = 0;
        for (short s : f) sum += (double) s * s;
        return Math.sqrt(sum / f.length);
    }
}
