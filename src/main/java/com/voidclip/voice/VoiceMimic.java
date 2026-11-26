package com.voidclip.voice;

import com.voidclip.VoidClip;
import com.voidclip.entity.Mimicry;
import com.voidclip.entity.SkinStealer;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.level.EchoProfile;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Says something you said, from where it's standing, the way it would sound from there. Every listener gets their
 * own copy: the one around the corner hears it muffled through the wall, the one across the hall hears more of the
 * hall than of the voice. Close up, in plain sight, it is very nearly just you.
 */
final class VoiceMimic implements Mimicry.Voice {
    static final boolean DEBUG = Boolean.getBoolean("voidclip.voiceDebug");
    private static final int MAX_EARS = 4;
    private static final ExecutorService DSP = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "VoidClip voice");
        t.setDaemon(true);
        return t;
    });

    private final VoicechatServerApi api;
    private final VoiceMemory memory;

    VoiceMimic(VoicechatServerApi api, VoiceMemory memory) {
        this.api = api;
        this.memory = memory;
    }

    @Override
    public boolean speak(SkinStealer from, UUID victim, Mimicry.Moment moment) {
        if (!(from.level() instanceof ServerLevel level)) return false;
        Random r = new Random();
        PhraseBuffer.Phrase said = memory.pick(victim, moment, r);
        if (said == null) return false;
        short[] pcm = said.pcm();
        if (moment == Mimicry.Moment.HURT && pcm.length > PhraseBuffer.RATE * 9 / 10) {
            short[] cut = new short[PhraseBuffer.RATE * 9 / 10];
            System.arraycopy(pcm, 0, cut, 0, cut.length);
            pcm = cut;
        }
        BackroomsLevel here = BackroomsLevel.at(from.getX());
        EchoProfile room = here.echo();
        float range = Mth.clamp(here.fogFar() * 0.9f, 24f, 64f);

        List<ServerPlayer> ears = level.players().stream()
                .filter(p -> !p.isSpectator() && p.distanceToSqr(from) < (range + 4) * (range + 4))
                .sorted(Comparator.comparingDouble(p -> p.distanceToSqr(from))).limit(MAX_EARS).toList();
        if (ears.isEmpty()) return false;

        double wrong = room != null ? room.pitchWrong : 0;
        double age = Math.min(0.04, from.tickCount / (20.0 * 600) * 0.04);
        final short[] phrase = pcm;
        for (ServerPlayer ear : ears) {
            VoiceRender.Params p = new VoiceRender.Params();
            switch (moment) {
                case NEAR -> { p.pitch = 0.993 + r.nextDouble() * 0.01; p.glitch = 0.012; }
                case ANSWER -> { p.pitch = 0.99 + r.nextDouble() * 0.012; p.glitch = 0.02; }
                case CALL -> { p.pitch = 0.985 + r.nextDouble() * 0.015; p.glitch = 0.025; p.gain = 1.1; }
                case HURT -> { p.pitch = 1.02 + r.nextDouble() * 0.02; p.glitch = 0; p.gain = 1.15; }
                case REVEAL -> { p.pitch = 0.72; p.glitch = 0.3; p.gain = 1.25; }
            }
            if (moment != Mimicry.Moment.REVEAL) {
                p.pitch -= wrong * 0.5;
                p.glitch += wrong * 1.5 + age;
            }
            p.distance = ear.distanceTo(from);
            p.occluded = !from.hasLineOfSight(ear);
            p.room = room;
            EntityAudioChannel channel = api.createEntityAudioChannel(UUID.randomUUID(), api.fromEntity(from));
            if (channel == null) continue;
            channel.setDistance(range);
            channel.setWhispering(said.whisper());
            UUID only = ear.getUUID();
            channel.setFilter(sp -> sp.getUuid().equals(only));
            long seed = r.nextLong();
            if (DEBUG) {
                VoidClip.LOGGER.info("[voidclip voice] {} {}s phrase to a listener {} blocks away, occluded={}, room={}, pitch={}",
                        moment, String.format("%.1f", phrase.length / 48000.0), String.format("%.1f", p.distance), p.occluded,
                        here.displayName(), String.format("%.3f", p.pitch));
            }
            DSP.execute(() -> {
                try {
                    short[] out = VoiceRender.render(phrase, p, new Random(seed));
                    OpusEncoder encoder = api.createEncoder();
                    AudioPlayer player = api.createAudioPlayer(channel, encoder, out);
                    player.setOnStopped(encoder::close);
                    player.startPlaying();
                } catch (RuntimeException e) {
                    VoidClip.LOGGER.warn("Skin-Stealer voice failed", e);
                }
            });
        }
        return true;
    }

    @Override
    public long lastPhraseEnded(UUID player) {
        return memory.lastEnded(player);
    }

    @Override
    public boolean speaking(UUID player) {
        return memory.speaking(player);
    }

    @Override
    public void forget(UUID player) {
        memory.forget(player);
    }

    @Override
    public int phrases(UUID player) {
        return memory.count(player);
    }

    @Override
    public void inject(UUID player, short[] pcm) {
        memory.inject(player, pcm, System.currentTimeMillis());
    }
}
