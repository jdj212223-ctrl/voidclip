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
        short[] out = VoiceGarble.garble(said, 0.9 + r.nextDouble() * 0.07, room, r);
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
}
