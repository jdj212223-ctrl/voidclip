package com.voidclip.voice;

import com.voidclip.VoidClip;
import com.voidclip.entity.NoiseTracker;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.level.EchoProfile;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple Voice Chat integration. Only ever loaded by SVC itself, so VoidClip runs fine without it.
 * Inside, your microphone gets the level's reverb, and your voice comes back to you, late, from the wrong side.
 */
@ForgeVoicechatPlugin
public class VoidClipVoicePlugin implements VoicechatPlugin {
    private static final Map<UUID, VoiceEcho> ECHOES = new ConcurrentHashMap<>();
    private VoicechatServerApi api;

    @Override
    public String getPluginId() {
        return VoidClip.MODID;
    }

    @Override
    public void registerEvents(EventRegistration reg) {
        reg.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
        reg.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
        reg.registerEvent(PlayerDisconnectedEvent.class, e -> close(e.getPlayerUuid()));
    }

    private void onMicrophone(MicrophonePacketEvent e) {
        VoicechatConnection sender = e.getSenderConnection();
        if (api == null || sender == null || !(sender.getPlayer().getPlayer() instanceof ServerPlayer sp)) return;
        UUID id = sp.getUUID();
        if (!BackroomsLevel.isBackrooms(sp.level())) {
            close(id);
            return;
        }
        boolean whisper = e.getPacket().isWhispering();
        // Things in here hunt by sound. Your voice is a sound.
        NoiseTracker.mark(id, whisper ? 10 : 28);
        EchoProfile profile = BackroomsLevel.at(sp.getX()).echo();
        byte[] opus = e.getPacket().getOpusEncodedData();
        if (profile == null || opus == null || opus.length == 0) return;
        try {
            byte[] out = ECHOES.computeIfAbsent(id, u -> new VoiceEcho(api)).onMic(sp, opus, profile, whisper);
            if (out != null) e.getPacket().setOpusEncodedData(out);
        } catch (RuntimeException ex) {
            VoidClip.LOGGER.warn("Voice echo failed for {}", sp.getGameProfile().getName(), ex);
            close(id);
        }
    }

    private static void close(UUID id) {
        VoiceEcho echo = ECHOES.remove(id);
        if (echo != null) echo.close();
    }
}
