package com.voidclip.client.sound;

import com.voidclip.client.ClientState;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** The fluorescent hum. The only ambient sound there is. */
public class HumSoundInstance extends AbstractTickableSoundInstance implements VoidSound {
    public HumSoundInstance() {
        super(ModSounds.AMBIENT_HUM.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.01f;
    }

    @Override
    public void tick() {
        float target = ClientState.level == null ? 0f : ClientState.level.humVolume();
        volume += (target - volume) * 0.05f;
        if (target == 0f && volume < 0.005f) stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
