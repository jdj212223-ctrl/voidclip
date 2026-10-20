package com.voidclip.level;

/**
 * Acoustic description of a level. The reverb half maps onto OpenAL EFX EAX-reverb parameters,
 * the tap half drives discrete delayed replays (EFX can't delay past ~0.4s) and voice chat.
 */
public final class EchoProfile {
    public final float decay, density, diffusion, gain, gainHF, decayHFRatio;
    public final float reflGain, reflDelay, lateGain, lateDelay, echoTime, echoDepth, modDepth;
    /** High-frequency gain of the dry path; below 1 sounds muffled/wet. */
    public final float directHF;
    public final int[] tapTicks;
    public final float[] tapVolumes;
    /** How far off the returned pitch is; deep levels answer in the wrong voice. */
    public final float pitchWrong;
    /** Echoes return from the mirrored direction. */
    public final boolean mirror;
    public final float voiceDelay;
    public final float voiceFeedback;

    private EchoProfile(Builder b) {
        decay = b.decay; density = b.density; diffusion = b.diffusion; gain = b.gain; gainHF = b.gainHF;
        decayHFRatio = b.decayHFRatio; reflGain = b.reflGain; reflDelay = b.reflDelay; lateGain = b.lateGain;
        lateDelay = b.lateDelay; echoTime = b.echoTime; echoDepth = b.echoDepth; modDepth = b.modDepth;
        directHF = b.directHF; tapTicks = b.tapTicks; tapVolumes = b.tapVolumes; pitchWrong = b.pitchWrong;
        mirror = b.mirror; voiceDelay = b.voiceDelay; voiceFeedback = b.voiceFeedback;
    }

    public static Builder reverb(float decay, float gainHF, float reflGain, float lateGain) {
        Builder b = new Builder();
        b.decay = decay; b.gainHF = gainHF; b.reflGain = reflGain; b.lateGain = lateGain;
        return b;
    }

    /** Footsteps in the overworld after you've been inside: barely there, but there. */
    public static final EchoProfile OVERWORLD_STEPS = reverb(1.6f, 0.7f, 0.3f, 0.6f).gain(0.25f)
            .taps(new int[]{7}, new float[]{0.12f}).build();

    public static final class Builder {
        float decay = 2f, density = 0.8f, diffusion = 0.9f, gain = 0.45f, gainHF = 0.7f, decayHFRatio = 0.8f;
        float reflGain = 0.5f, reflDelay = 0.02f, lateGain = 1.4f, lateDelay = 0.03f;
        float echoTime = 0.2f, echoDepth = 0.1f, modDepth = 0.05f, directHF = 1f;
        int[] tapTicks = {8};
        float[] tapVolumes = {0.25f};
        float pitchWrong = 0f;
        boolean mirror = false;
        float voiceDelay = 0.4f, voiceFeedback = 0.35f;

        public Builder shape(float density, float diffusion, float decayHFRatio) {
            this.density = density; this.diffusion = diffusion; this.decayHFRatio = decayHFRatio; return this;
        }
        public Builder delays(float reflDelay, float lateDelay) { this.reflDelay = reflDelay; this.lateDelay = lateDelay; return this; }
        public Builder echo(float time, float depth) { this.echoTime = time; this.echoDepth = depth; return this; }
        public Builder gain(float gain) { this.gain = gain; return this; }
        public Builder mod(float depth) { this.modDepth = depth; return this; }
        public Builder muffle(float directHF) { this.directHF = directHF; return this; }
        public Builder taps(int[] ticks, float[] volumes) { this.tapTicks = ticks; this.tapVolumes = volumes; return this; }
        public Builder wrong(float pitch) { this.pitchWrong = pitch; return this; }
        public Builder mirror() { this.mirror = true; return this; }
        public Builder voice(float delay, float feedback) { this.voiceDelay = delay; this.voiceFeedback = feedback; return this; }
        public EchoProfile build() { return new EchoProfile(this); }
    }
}
