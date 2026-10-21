package com.voidclip.client.sound;

import com.voidclip.client.ClientState;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Level Fun's party. Always in the next room over, never this one: it drifts to stay a little way off,
 * and comes back slightly off-key.
 */
public class PartyMusicInstance extends AbstractTickableSoundInstance implements VoidSound {
    private double angle;

    public PartyMusicInstance() {
        super(ModSounds.PARTY_MUSIC.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = 1.2f;
        this.angle = random.nextDouble() * Math.PI * 2;
        place();
    }

    private void place() {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        x = p.getX() + Math.cos(angle) * 12;
        y = p.getEyeY() + 1;
        z = p.getZ() + Math.sin(angle) * 12;
    }

    @Override
    public void tick() {
        if (ClientState.level != BackroomsLevel.LEVEL_FUN) {
            stop();
            return;
        }
        angle += 0.002;
        place();
        pitch = 0.97f + (float) Math.sin(angle * 9) * 0.015f;
    }
}
