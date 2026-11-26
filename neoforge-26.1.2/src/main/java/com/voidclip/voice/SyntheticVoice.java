package com.voidclip.voice;

import java.util.Random;

/**
 * A made-up voice: a buzz through two moving formants, chopped into syllables and words. Nobody's real speech.
 * It's what the tests and /voidclip debug feed the mimicry with, so the whole path can be heard without a microphone.
 */
public final class SyntheticVoice {
    private SyntheticVoice() {}

    public static short[] phrase(double seconds, long seed) {
        Random r = new Random(seed);
        int rate = PhraseBuffer.RATE;
        int n = (int) (seconds * rate);
        double[] buf = new double[n];
        double f0 = 110 + r.nextDouble() * 90;
        double phase = 0;
        double[] vowelsF1 = {730, 270, 530, 660, 300, 440};
        double[] vowelsF2 = {1090, 2290, 1840, 1720, 870, 1020};
        int syll = rate / 4;
        double b1 = 0, b2 = 0, s1 = 0, s2 = 0, s3 = 0, s4 = 0;
        for (int i = 0; i < n; i++) {
            int si = i / syll;
            Random sr = new Random(seed * 31 + si);
            boolean gap = sr.nextInt(6) == 0; // a pause between words
            int v = sr.nextInt(vowelsF1.length);
            double t = (i % syll) / (double) syll;
            double env = gap ? 0 : Math.sin(Math.PI * t) * (0.7 + 0.3 * sr.nextDouble());
            double f = f0 * (1 + 0.04 * Math.sin(2 * Math.PI * 5 * i / rate) - 0.1 * i / n);
            phase += f / rate;
            double buzz = (phase % 1.0) * 2 - 1; // sawtooth glottal pulse
            // two resonators
            double y1 = resonate(buzz, vowelsF1[v], 90, rate, b1, s1);
            s1 = b1; b1 = y1;
            double y2 = resonate(buzz, vowelsF2[v], 120, rate, b2, s2);
            s2 = b2; b2 = y2;
            double y = (y1 + 0.6 * y2) * env;
            buf[i] = y;
        }
        double peak = 1e-9;
        for (double y : buf) peak = Math.max(peak, Math.abs(y));
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = (short) Math.round(buf[i] / peak * 14000);
        return out;
    }

    /** Two-pole resonator, one sample. */
    private static double resonate(double x, double freq, double bw, int rate, double y1, double y2) {
        double rr = Math.exp(-Math.PI * bw / rate);
        double a1 = 2 * rr * Math.cos(2 * Math.PI * freq / rate);
        double a2 = -rr * rr;
        return (1 - rr) * x + a1 * y1 + a2 * y2;
    }
}
