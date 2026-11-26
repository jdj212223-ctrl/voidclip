package com.voidclip.voice;

import com.voidclip.level.EchoProfile;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Turns a phrase someone said into the same phrase said by something standing over there: as far away as it is,
 * through whatever is in between, in the room it's in. Pure Java, so it can be tested without voice chat.
 *
 * It aims to be convincing first. The wrongness is small and rare: a pitch a hair off, now and then a syllable said
 * twice. Only the reveal is allowed to sound like what it is.
 */
public final class VoiceRender {
    static final int RATE = 48000;
    private static final int GRAIN = RATE * 3 / 50; // 60 ms

    /** How to say it. */
    public static final class Params {
        /** Playback rate; below 1 is slower and lower. */
        public double pitch = 1.0;
        /** Chance per 60 ms grain of catching and repeating it. */
        public double glitch = 0;
        /** Distance to the listener, in blocks. Far voices lose their top end and gain room. */
        public double distance = 8;
        /** A wall or a corner in the way. */
        public boolean occluded;
        @Nullable public EchoProfile room;
        /** Loudness relative to the original. */
        public double gain = 1.0;
    }

    private VoiceRender() {}

    public static short[] render(short[] in, Params p, Random r) {
        // 1. Rate: a tape run a little slow (or, for the reveal, a lot).
        double pitch = Math.max(0.5, Math.min(1.5, p.pitch));
        int n = Math.max(1, (int) (in.length / pitch));
        float[] x = new float[n];
        for (int i = 0; i < n; i++) {
            double pos = i * pitch;
            int a = (int) pos;
            float f = (float) (pos - a);
            float s0 = in[Math.min(a, in.length - 1)], s1 = in[Math.min(a + 1, in.length - 1)];
            x[i] = (s0 + (s1 - s0) * f) / 32768f;
        }
        // 2. Now and then a grain caught and said again, crossfaded so it's a stutter, not a click.
        if (p.glitch > 0) x = stutter(x, p.glitch, r);

        // 3. Distance and walls: air eats the highs; a wall eats most of what's left and some of the level.
        double cutoff = Math.max(1800, Math.min(9500, 9500 / (1 + p.distance / 10)));
        x = lowpass(x, cutoff);
        if (p.occluded) {
            x = lowpass(lowpass(x, 950), 1400);
            for (int i = 0; i < x.length; i++) x[i] *= 0.7f;
        }

        // 4. The room. Further away, more of what you hear is the room rather than the voice.
        int tail = 0;
        if (p.room != null) {
            EchoProfile room = p.room;
            float wet = (float) Math.max(0.12, Math.min(0.7, 0.1 + p.distance / 40 + (p.occluded ? 0.18 : 0)));
            tail = (int) (Math.min(3.0, room.decay * 0.45) * RATE);
            float[] y = new float[x.length + tail];
            System.arraycopy(x, 0, y, 0, x.length);
            // One clear echo if the level has one: a hard wall at the far end.
            if (room.echoTime > 0.05f && room.echoDepth > 0.05f) {
                int d = (int) (room.echoTime * RATE);
                float g = room.echoDepth * 0.45f;
                for (int i = y.length - 1; i >= d; i--) y[i] += y[i - d] * g;
            }
            Reverb rev = new Reverb();
            rev.configure(room);
            float[] out = new float[y.length];
            rev.process(y, out, wet);
            // The direct part gets quieter with distance; the room doesn't.
            float direct = (float) Math.max(0.35, 1 - p.distance / 50);
            for (int i = 0; i < out.length; i++) out[i] = out[i] - y[i] * (1 - direct);
            x = out;
        }

        // 5. As loud as they said it (times gain), never clipping.
        double inRms = PhraseBuffer.rms(in) / 32768.0;
        double outRms = rms(x, x.length - tail);
        double g = outRms > 1e-6 ? inRms / outRms * p.gain : 1;
        float peak = 1e-4f;
        for (float v : x) peak = Math.max(peak, Math.abs(v));
        g = Math.min(g, 0.95 / peak);
        int fade = RATE / 100;
        int len = x.length - x.length % 960;
        short[] out = new short[len];
        for (int i = 0; i < len; i++) {
            float e = Math.min(1f, Math.min(i, len - 1 - i) / (float) fade);
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(x[i] * g * e * 32767f)));
        }
        return out;
    }

    private static float[] stutter(float[] x, double chance, Random r) {
        float[] y = new float[x.length + GRAIN * 6];
        int w = 0, repeats = 0;
        int xf = 240; // 5 ms crossfades
        for (int g = 0; g + GRAIN <= x.length; g += GRAIN) {
            int times = repeats < 5 && r.nextDouble() < chance ? 2 : 1;
            repeats += times - 1;
            for (int t = 0; t < times && w + GRAIN <= y.length; t++) {
                for (int i = 0; i < GRAIN; i++) {
                    float e = Math.min(1f, Math.min(i, GRAIN - 1 - i) / (float) xf);
                    float v = x[g + i];
                    y[w + i] += t == 0 && times == 1 ? v : v * e;
                }
                w += GRAIN;
            }
        }
        int rest = x.length - (x.length / GRAIN) * GRAIN;
        if (w + rest <= y.length) System.arraycopy(x, x.length - rest, y, w, rest);
        w += rest;
        float[] z = new float[Math.min(w, y.length)];
        System.arraycopy(y, 0, z, 0, z.length);
        return z;
    }

    static float[] lowpass(float[] x, double hz) {
        double a = Math.exp(-2 * Math.PI * hz / RATE);
        float[] y = new float[x.length];
        float s = 0;
        for (int i = 0; i < x.length; i++) {
            s = (float) ((1 - a) * x[i] + a * s);
            y[i] = s;
        }
        return y;
    }

    private static double rms(float[] x, int n) {
        n = Math.max(1, Math.min(n, x.length));
        double sum = 0;
        for (int i = 0; i < n; i++) sum += x[i] * x[i];
        return Math.sqrt(sum / n);
    }
}
