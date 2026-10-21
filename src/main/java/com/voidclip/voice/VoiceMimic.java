package com.voidclip.voice;

import com.voidclip.entity.Mimicry;
import com.voidclip.entity.SkinStealer;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.level.EchoProfile;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Says something you said, from where it's standing. Slower, a little lower, a syllable caught and repeated,
 * the top and bottom of the voice gone, as if it learned it through a wall.
 */
final class VoiceMimic implements Mimicry.Voice {
    private static final int GRAIN = VoiceMemory.RATE / 25; // 40 ms

    private final VoicechatServerApi api;
    private final VoiceMemory memory;

    VoiceMimic(VoicechatServerApi api, VoiceMemory memory) {
        this.api = api;
        this.memory = memory;
    }

    @Override
    public boolean speak(SkinStealer from, UUID victim) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        short[] said = memory.recall(victim, 1.2, 1.8 + r.nextDouble() * 1.8);
        if (said == null) return false;
        EchoProfile room = BackroomsLevel.at(from.getX()).echo();
        short[] out = garble(said, 0.9 + r.nextDouble() * 0.07, room, r);
        EntityAudioChannel channel = api.createEntityAudioChannel(UUID.randomUUID(), api.fromEntity(from));
        if (channel == null) return false;
        channel.setDistance(28f);
        OpusEncoder encoder = api.createEncoder();
        AudioPlayer player = api.createAudioPlayer(channel, encoder, out);
        player.setOnStopped(encoder::close);
        player.startPlaying();
        return true;
    }

    @Override
    public void forget(UUID player) {
        memory.forget(player);
    }

    static short[] garble(short[] in, double pitch, EchoProfile room, ThreadLocalRandom r) {
        // Slower and lower: read through it at less than real speed.
        int n = (int) (in.length / pitch);
        float[] x = new float[n];
        for (int i = 0; i < n; i++) {
            double pos = i * pitch;
            int a = (int) pos;
            float f = (float) (pos - a);
            float s0 = in[Math.min(a, in.length - 1)], s1 = in[Math.min(a + 1, in.length - 1)];
            x[i] = (s0 + (s1 - s0) * f) / 32768f;
        }
        // Grains: now and then one repeats, as if it had to try that part again.
        float[] y = new float[n + GRAIN * 8];
        int w = 0;
        int prev = -1;
        for (int g = 0; g + GRAIN <= n && w + GRAIN <= y.length; g += GRAIN) {
            int src = g;
            double roll = r.nextDouble();
            if (prev >= 0 && roll < 0.08) src = prev;
            for (int i = 0; i < GRAIN; i++) {
                float fade = Math.min(1f, Math.min(i, GRAIN - 1 - i) / 96f);
                y[w + i] += x[src + i] * (0.6f + 0.4f * fade);
            }
            w += GRAIN;
            if (src == prev && roll < 0.03 && w + GRAIN <= y.length) {
                for (int i = 0; i < GRAIN; i++) y[w + i] += x[src + i] * 0.8f;
                w += GRAIN;
            }
            prev = g;
        }
        float[] z = new float[w];
        // Through a wall: high-pass ~250 Hz, low-pass ~2.8 kHz.
        double hpA = Math.exp(-2 * Math.PI * 250 / VoiceMemory.RATE), lpA = Math.exp(-2 * Math.PI * 2800 / VoiceMemory.RATE);
        float hpPrevIn = 0, hpPrevOut = 0, lp = 0;
        for (int i = 0; i < w; i++) {
            float hp = (float) (hpA * (hpPrevOut + y[i] - hpPrevIn));
            hpPrevIn = y[i];
            hpPrevOut = hp;
            lp = (float) ((1 - lpA) * hp + lpA * lp);
            z[i] = lp;
        }
        if (room != null) {
            Reverb rev = new Reverb();
            rev.configure(room);
            float[] wet = new float[w];
            rev.process(z, wet, 0.45f);
            z = wet;
        }
        float peak = 1e-4f;
        for (float v : z) peak = Math.max(peak, Math.abs(v));
        float gain = Math.min(3f, 0.7f / peak);
        int fade = VoiceMemory.RATE / 30;
        short[] out = new short[w - w % 960];
        for (int i = 0; i < out.length; i++) {
            float e = Math.min(1f, Math.min(i, out.length - 1 - i) / (float) fade);
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(z[i] * gain * e * 32767f)));
        }
        return out;
    }
}
