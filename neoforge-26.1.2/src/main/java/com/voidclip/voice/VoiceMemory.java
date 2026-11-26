package com.voidclip.voice;

import com.voidclip.entity.Mimicry;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each player said inside, as whole phrases ({@link PhraseBuffer}), for Skin-Stealers to borrow.
 * Memory only. Never written anywhere, never logged. At most {@link PhraseBuffer#CAP_SECONDS} seconds per player;
 * zeroed and dropped the moment the player leaves the backrooms, logs out, or opts out.
 */
final class VoiceMemory {
    private static final class Held {
        final OpusDecoder decoder;
        final PhraseBuffer phrases = new PhraseBuffer();

        Held(OpusDecoder decoder) {
            this.decoder = decoder;
        }
    }

    private final VoicechatServerApi api;
    private final Map<UUID, Held> held = new ConcurrentHashMap<>();

    VoiceMemory(VoicechatServerApi api) {
        this.api = api;
    }

    /** Voice chat thread. */
    void hear(UUID player, byte[] opus, boolean whisper) {
        Held h = held.computeIfAbsent(player, u -> new Held(api.createDecoder()));
        short[] frame;
        synchronized (h) {
            if (h.decoder.isClosed()) return;
            frame = h.decoder.decode(opus);
        }
        h.phrases.add(frame, whisper, System.currentTimeMillis());
    }

    /** Test hook: a phrase as if it had been said, already decoded. Only ever fed synthetic audio. */
    void inject(UUID player, short[] pcm, long now) {
        Held h = held.computeIfAbsent(player, u -> new Held(api.createDecoder()));
        for (int i = 0; i + PhraseBuffer.FRAME <= pcm.length; i += PhraseBuffer.FRAME) {
            short[] f = new short[PhraseBuffer.FRAME];
            System.arraycopy(pcm, i, f, 0, f.length);
            h.phrases.add(f, false, now + i / 48);
        }
        h.phrases.poll(now + pcm.length / 48 + 1000);
    }

    @Nullable
    PhraseBuffer.Phrase pick(UUID player, Mimicry.Moment moment, Random r) {
        Held h = held.get(player);
        if (h == null) return null;
        h.phrases.poll(System.currentTimeMillis());
        return h.phrases.pick(moment, r);
    }

    long lastEnded(UUID player) {
        Held h = held.get(player);
        if (h == null) return 0;
        h.phrases.poll(System.currentTimeMillis());
        return h.phrases.lastEnded();
    }

    boolean speaking(UUID player) {
        Held h = held.get(player);
        return h != null && h.phrases.speaking(System.currentTimeMillis());
    }

    int count(UUID player) {
        Held h = held.get(player);
        return h == null ? 0 : h.phrases.count();
    }

    void forget(UUID player) {
        Held h = held.remove(player);
        if (h == null) return;
        h.phrases.clear();
        synchronized (h) {
            h.decoder.close();
        }
    }

    void clear() {
        for (UUID id : held.keySet()) forget(id);
    }
}
