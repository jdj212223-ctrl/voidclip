package com.voidclip.client.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

public class EchoSoundInstance extends AbstractSoundInstance implements VoidSound {
    public EchoSoundInstance(ResourceLocation location, SoundSource source, float volume, float pitch,
                             double x, double y, double z, SoundInstance.Attenuation attenuation, boolean relative) {
        super(location, source, SoundInstance.createUnseededRandom());
        this.volume = volume;
        this.pitch = pitch;
        this.x = x;
        this.y = y;
        this.z = z;
        this.attenuation = attenuation;
        this.relative = relative;
        this.looping = false;
        this.delay = 0;
    }
}
