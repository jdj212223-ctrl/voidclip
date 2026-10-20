package com.voidclip.client.sound;

import com.voidclip.entity.Clown;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Carnival music. The only music anywhere. It's coming from something that's running at you. */
public class ClownMusicInstance extends AbstractTickableSoundInstance implements VoidSound {
    private final Clown clown;

    public ClownMusicInstance(Clown clown) {
        super(ModSounds.CLOWN_MUSIC.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.clown = clown;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.4f;
        this.x = clown.getX();
        this.y = clown.getY();
        this.z = clown.getZ();
    }

    public Clown clown() {
        return clown;
    }

    @Override
    public void tick() {
        var player = Minecraft.getInstance().player;
        if (clown.isRemoved() || player == null || clown.distanceToSqr(player) > 48 * 48) {
            stop();
            return;
        }
        x = clown.getX();
        y = clown.getY() + 1;
        z = clown.getZ();
        // slightly off-speed, more so the faster it's moving
        pitch = 0.94f + (float) clown.getDeltaMovement().horizontalDistance() * 0.4f;
    }
}
