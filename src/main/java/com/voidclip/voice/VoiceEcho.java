package com.voidclip.voice;

import com.voidclip.data.TraumaManager;
import com.voidclip.level.EchoProfile;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One speaker's voice inside. The direct voice gets the room's reverb; a copy goes into a delay line
 * and comes back later, from somewhere you aren't, a little different each time.
 */
final class VoiceEcho {
    private static final int RATE = 48000;
    private static final int FRAME = 960;
    private static final int RING = RATE * 10;
    private static final float[] SILENCE = new float[FRAME];

    private final VoicechatServerApi api;
    private final OpusDecoder decoder;
    private final OpusEncoder encoder;
    private final Reverb room = new Reverb();
    private final Reverb tail = new Reverb();
    private final ConcurrentLinkedQueue<float[]> input = new ConcurrentLinkedQueue<>();

    // Only touched from the audio player thread.
    private final float[] ring = new float[RING];
    private long write;
    private double phase;
    private int framesSinceInput;

    private volatile EchoProfile profile;
    private volatile ServerPlayer speaker;
    private volatile float drift;
    private volatile float gain = 0.55f;
    private volatile boolean resetRing;
    private Vec3 wrongDirection = new Vec3(1, 0, 0);
    private LocationalAudioChannel channel;
    private AudioPlayer player;

    VoiceEcho(VoicechatServerApi api) {
        this.api = api;
        this.decoder = api.createDecoder();
        this.encoder = api.createEncoder();
    }

    /** @return re-encoded direct voice with the room's reverb on it, or null to leave the packet alone */
    byte[] onMic(ServerPlayer sp, byte[] opus, EchoProfile p, boolean whisper) {
        this.speaker = sp;
        this.profile = p;
        // The longer you stay, the less your echo sounds like you.
        long ticks = TraumaManager.get(sp).backroomsTicks;
        this.drift = (float) Math.min(0.03, ticks / (20.0 * 60 * 60) * 0.03) + p.pitchWrong * 0.25f;
        // Whispering still echoes. There is no quiet.
        this.gain = whisper ? 0.95f : 0.55f;

        short[] pcm = decoder.decode(opus);
        if (pcm == null || pcm.length == 0) return null;
        float[] f = new float[pcm.length];
        for (int i = 0; i < pcm.length; i++) f[i] = pcm[i] / 32768f;
        if (input.size() < 60) input.add(f.clone());

        room.configure(p);
        float[] mixed = new float[f.length];
        room.process(f, mixed, whisper ? 0.8f : 0.5f);
        ensurePlaying(sp);
        return encoder.encode(toShort(mixed));
    }

    private synchronized void ensurePlaying(ServerPlayer sp) {
        if (player != null && !player.isStopped()) return;
        double a = ThreadLocalRandom.current().nextDouble() * Math.PI * 2;
        wrongDirection = new Vec3(Math.cos(a), 0, Math.sin(a));
        channel = api.createLocationalAudioChannel(UUID.randomUUID(), api.fromServerLevel(sp.serverLevel()), position(sp));
        channel.setDistance(profile != null && profile.mirror ? 64f : 40f);
        resetRing = true;
        framesSinceInput = 0;
        player = api.createAudioPlayer(channel, api.createEncoder(), this::nextFrame);
        player.startPlaying();
    }

    private de.maxhenkel.voicechat.api.Position position(ServerPlayer sp) {
        EchoProfile p = profile;
        Vec3 eye = sp.getEyePosition();
        Vec3 at;
        if (p != null && p.mirror) {
            // From directly behind you. From the direction you're not looking.
            Vec3 look = sp.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
            at = eye.subtract(look.normalize().scale(p.voiceDelay > 2 ? 24 : 14));
        } else {
            at = eye.add(wrongDirection.scale(10));
        }
        return api.createPosition(at.x, at.y, at.z);
    }

    private short[] nextFrame() {
        EchoProfile p = profile;
        ServerPlayer sp = speaker;
        if (p == null || sp == null || sp.isRemoved()) return null;
        if (resetRing) {
            Arrays.fill(ring, 0);
            resetRing = false;
        }
        float[] in = input.poll();
        if (in == null || in.length != FRAME) {
            in = SILENCE;
            framesSinceInput++;
        } else {
            framesSinceInput = 0;
        }
        int delay = (int) (Math.max(0.05f, p.voiceDelay) * RATE);
        float fb = p.voiceFeedback;
        float d = drift;
        float g = gain;
        float[] out = new float[FRAME];
        for (int i = 0; i < FRAME; i++) {
            phase += 2 * Math.PI * 0.31 / RATE;
            double mod = delay * (1 + d * Math.sin(phase));
            float delayed = read(write - mod);
            ring[(int) (write % RING)] = in[i] + delayed * fb;
            out[i] = delayed * g;
            write++;
        }
        tail.configure(p);
        tail.process(out, out, 0.6f);

        long tailFrames = (long) (p.voiceDelay * RATE / FRAME) * 4 + 100;
        if (framesSinceInput > tailFrames) return null;
        channel.updateLocation(position(sp));
        return toShort(out);
    }

    private float read(double pos) {
        long i = (long) Math.floor(pos);
        float frac = (float) (pos - i);
        float a = ring[(int) Math.floorMod(i, (long) RING)];
        float b = ring[(int) Math.floorMod(i + 1, (long) RING)];
        return a + (b - a) * frac;
    }

    private static short[] toShort(float[] f) {
        short[] s = new short[f.length];
        for (int i = 0; i < f.length; i++) s[i] = (short) Math.max(-32768, Math.min(32767, Math.round(f[i] * 32767f)));
        return s;
    }

    synchronized void close() {
        if (player != null) player.stopPlaying();
        decoder.close();
        encoder.close();
    }
}
