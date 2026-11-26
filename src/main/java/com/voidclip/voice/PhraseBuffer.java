package com.voidclip.voice;

import com.voidclip.entity.Mimicry;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * One player's recent speech, cut into whole phrases the way they said them: from the first word to the last,
 * pauses between words kept, silence before and after dropped. Pure Java (no voice chat types), so it can be tested.
 *
 * Privacy, as before: memory only, never on disk or in a log, at most {@link #CAP_SECONDS} seconds held in total
 * (the oldest phrase goes first), zeroed when cleared.
 */
public final class PhraseBuffer {
    public static final int RATE = 48000;
    public static final int FRAME = 960;
    public static final int CAP_SECONDS = 10;
    private static final int CAP = RATE * CAP_SECONDS;
    /** Frames quieter than this (RMS, 16-bit) are breath and room noise, not words. */
    static final double SPEECH_RMS = 500;
    /** A gap in packets this long ends a phrase: voice chat stops sending when you stop talking. */
    static final long GAP_MS = 260;
    /** So does this many quiet frames in a row (300 ms) while still sending. */
    private static final int QUIET_END = 15;
    private static final int MAX_FRAMES = 4 * RATE / FRAME;
    private static final int MIN_SPEECH_FRAMES = 15;

    public record Phrase(short[] pcm, boolean whisper, double loudness, long endedAt) {
        public double seconds() {
            return pcm.length / (double) RATE;
        }
    }

    private final ArrayDeque<Phrase> phrases = new ArrayDeque<>();
    private final List<short[]> open = new ArrayList<>();
    private int openSpeech, openQuietRun;
    private boolean openWhisper;
    private long lastFrameAt;
    private long lastEnded;
    private int held;

    /** One decoded 20 ms frame, as it arrived. */
    public synchronized void add(short[] frame, boolean whisper, long now) {
        if (frame == null || frame.length == 0) return;
        if (!open.isEmpty() && now - lastFrameAt > GAP_MS) close(lastFrameAt);
        lastFrameAt = now;
        boolean speech = rms(frame) >= SPEECH_RMS;
        if (open.isEmpty() && !speech) return; // nothing said yet
        open.add(frame.clone());
        openWhisper |= whisper;
        if (speech) {
            openSpeech++;
            openQuietRun = 0;
        } else if (++openQuietRun >= QUIET_END) {
            close(now);
            return;
        }
        if (open.size() >= MAX_FRAMES) close(now);
    }

    /** Closes a phrase that's been left hanging by a gap. Cheap; call it whenever. */
    public synchronized void poll(long now) {
        if (!open.isEmpty() && now - lastFrameAt > GAP_MS) close(lastFrameAt);
    }

    public synchronized boolean speaking(long now) {
        return !open.isEmpty() && now - lastFrameAt <= GAP_MS;
    }

    public synchronized long lastEnded() {
        return lastEnded;
    }

    public synchronized int count() {
        return phrases.size();
    }

    public synchronized double heldSeconds() {
        return held / (double) RATE;
    }

    private void close(long at) {
        // Trailing quiet goes; the pauses in the middle stay.
        int n = open.size() - openQuietRun;
        boolean keep = openSpeech >= MIN_SPEECH_FRAMES && n > 0;
        if (keep) {
            short[] pcm = new short[n * FRAME];
            for (int i = 0; i < n; i++) {
                short[] f = open.get(i);
                System.arraycopy(f, 0, pcm, i * FRAME, Math.min(FRAME, f.length));
            }
            phrases.addLast(new Phrase(pcm, openWhisper, rms(pcm), at));
            held += pcm.length;
            while (held > CAP && !phrases.isEmpty()) {
                Phrase old = phrases.pollFirst();
                held -= old.pcm.length;
                Arrays.fill(old.pcm, (short) 0);
            }
            lastEnded = at;
        }
        for (short[] f : open) Arrays.fill(f, (short) 0);
        open.clear();
        openSpeech = 0;
        openQuietRun = 0;
        openWhisper = false;
    }

    /**
     * A phrase to say back, chosen for the moment: an answer is never the thing you just said, a call is something
     * you said loudly, a yelp is short. Null if nothing's held.
     */
    @Nullable
    public synchronized Phrase pick(Mimicry.Moment moment, Random r) {
        if (phrases.isEmpty()) return null;
        List<Phrase> all = new ArrayList<>(phrases);
        switch (moment) {
            case ANSWER -> {
                if (all.size() > 1) all.remove(all.size() - 1);
            }
            case CALL -> {
                all.sort(Comparator.comparingDouble(Phrase::loudness).reversed());
                all = all.subList(0, Math.max(1, (all.size() + 1) / 2));
            }
            case HURT -> {
                all.sort(Comparator.comparingDouble(Phrase::seconds));
                all = all.subList(0, Math.max(1, (all.size() + 2) / 3));
            }
            case REVEAL -> {
                all.sort(Comparator.comparingDouble(Phrase::seconds).reversed());
                all = all.subList(0, 1);
            }
            default -> {
            }
        }
        Phrase p = all.get(r.nextInt(all.size()));
        return new Phrase(p.pcm.clone(), p.whisper, p.loudness, p.endedAt);
    }

    public synchronized void clear() {
        for (Phrase p : phrases) Arrays.fill(p.pcm, (short) 0);
        phrases.clear();
        for (short[] f : open) Arrays.fill(f, (short) 0);
        open.clear();
        held = 0;
        openSpeech = 0;
        openQuietRun = 0;
    }

    static double rms(short[] f) {
        double sum = 0;
        for (short s : f) sum += (double) s * s;
        return f.length == 0 ? 0 : Math.sqrt(sum / f.length);
    }
}
