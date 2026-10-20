package com.voidclip.voice;

import com.voidclip.level.EchoProfile;

/** A small Schroeder/Freeverb-style reverb for 48 kHz mono voice. */
final class Reverb {
    private static final int[] COMB = {1760, 1694, 1623, 1548, 1390, 1476};
    private static final int[] ALLPASS = {605, 480, 371};

    private final float[][] comb = new float[COMB.length][];
    private final int[] combIdx = new int[COMB.length];
    private final float[] combStore = new float[COMB.length];
    private final float[] combGain = new float[COMB.length];
    private final float[][] ap = new float[ALLPASS.length][];
    private final int[] apIdx = new int[ALLPASS.length];
    private float damp = 0.3f;
    private EchoProfile configured;

    Reverb() {
        for (int i = 0; i < COMB.length; i++) comb[i] = new float[COMB[i]];
        for (int i = 0; i < ALLPASS.length; i++) ap[i] = new float[ALLPASS[i]];
    }

    void configure(EchoProfile p) {
        if (p == configured) return;
        configured = p;
        // Comb feedback near 1 runs away; cap the effective decay.
        float rt = Math.max(0.2f, Math.min(p.decay, 8f));
        for (int i = 0; i < COMB.length; i++) {
            double delaySec = COMB[i] / 48000.0;
            combGain[i] = (float) Math.min(0.97, Math.pow(10, -3 * delaySec / rt));
        }
        damp = 1f - Math.max(0f, Math.min(1f, p.gainHF)) * 0.8f;
    }

    void process(float[] in, float[] out, float wet) {
        for (int n = 0; n < in.length; n++) {
            float x = in[n] * 0.15f;
            float acc = 0;
            for (int i = 0; i < COMB.length; i++) {
                float[] b = comb[i];
                int idx = combIdx[i];
                float y = b[idx];
                combStore[i] = y * (1 - damp) + combStore[i] * damp;
                b[idx] = x + combStore[i] * combGain[i];
                combIdx[i] = (idx + 1) % b.length;
                acc += y;
            }
            for (int i = 0; i < ALLPASS.length; i++) {
                float[] b = ap[i];
                int idx = apIdx[i];
                float bo = b[idx];
                float y = -acc + bo;
                b[idx] = acc + bo * 0.5f;
                apIdx[i] = (idx + 1) % b.length;
                acc = y;
            }
            out[n] = in[n] + acc * wet;
        }
    }
}
