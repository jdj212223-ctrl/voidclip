package com.voidclip.client.sound;

import com.mojang.blaze3d.audio.Channel;
import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.client.ClientState;
import com.voidclip.level.EchoProfile;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * Attaches an EFX reverb send to every OpenAL source as it starts playing.
 * Runs entirely on Minecraft's sound thread (PlaySoundSourceEvent fires inside the channel executor).
 */
public final class EchoEngine {
    private static boolean tried;
    private static boolean available;
    private static boolean eax;
    private static int effect;
    private static int slot;
    private static int filter;
    private static EchoProfile applied;

    private EchoEngine() {}

    /** The OpenAL context was rebuilt; old handles are gone. */
    public static synchronized void reset() {
        tried = false;
        available = false;
        applied = null;
    }

    public static synchronized void onSource(Channel channel, SoundInstance sound) {
        EchoProfile p = ClientState.echoProfile;
        if (p == null && ClientState.overworldSteps && isStep(sound)) p = EchoProfile.OVERWORLD_STEPS;
        if (!VoidConfig.CLIENT.efxReverb.get()) p = null;
        if (!ensure()) return;
        int src = channel.source;
        try {
            if (p == null) {
                AL11.alSource3i(src, EXTEfx.AL_AUXILIARY_SEND_FILTER, EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
                AL10.alSourcei(src, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
                return;
            }
            if (p != applied) configure(p);
            AL11.alSource3i(src, EXTEfx.AL_AUXILIARY_SEND_FILTER, slot, 0, EXTEfx.AL_FILTER_NULL);
            if (p.directHF < 0.999f) {
                EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, 1f);
                EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, Mth.clamp(p.directHF, 0f, 1f));
                AL10.alSourcei(src, EXTEfx.AL_DIRECT_FILTER, filter);
            } else {
                AL10.alSourcei(src, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
            }
            AL10.alGetError();
        } catch (Throwable t) {
            VoidClip.LOGGER.warn("EFX reverb failed; disabling", t);
            available = false;
        }
    }

    private static boolean isStep(SoundInstance s) {
        return s.getIdentifier().getPath().endsWith(".step");
    }

    private static boolean ensure() {
        if (tried) return available;
        tried = true;
        try {
            long ctx = ALC10.alcGetCurrentContext();
            long dev = ALC10.alcGetContextsDevice(ctx);
            if (!ALC10.alcIsExtensionPresent(dev, "ALC_EXT_EFX")) {
                VoidClip.LOGGER.warn("OpenAL device has no EFX; the backrooms will not echo properly");
                return available = false;
            }
            AL10.alGetError();
            effect = EXTEfx.alGenEffects();
            slot = EXTEfx.alGenAuxiliaryEffectSlots();
            filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_EAXREVERB);
            eax = AL10.alGetError() == AL10.AL_NO_ERROR;
            if (!eax) EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
            EXTEfx.alAuxiliaryEffectSlotf(slot, EXTEfx.AL_EFFECTSLOT_GAIN, 1f);
            available = AL10.alGetError() == AL10.AL_NO_ERROR;
            applied = null;
        } catch (Throwable t) {
            VoidClip.LOGGER.warn("Could not initialise EFX", t);
            available = false;
        }
        return available;
    }

    private static void configure(EchoProfile p) {
        if (eax) {
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DENSITY, Mth.clamp(p.density, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DIFFUSION, Mth.clamp(p.diffusion, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAIN, Mth.clamp(p.gain, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAINHF, Mth.clamp(p.gainHF, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_TIME, Mth.clamp(p.decay, 0.1f, 20f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_HFRATIO, Mth.clamp(p.decayHFRatio, 0.1f, 2f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_GAIN, Mth.clamp(p.reflGain, 0f, 3.16f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_DELAY, Mth.clamp(p.reflDelay, 0f, 0.3f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_GAIN, Mth.clamp(p.lateGain, 0f, 10f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_DELAY, Mth.clamp(p.lateDelay, 0f, 0.1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_ECHO_TIME, Mth.clamp(p.echoTime, 0.075f, 0.25f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_ECHO_DEPTH, Mth.clamp(p.echoDepth, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_MODULATION_DEPTH, Mth.clamp(p.modDepth, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_AIR_ABSORPTION_GAINHF, 0.994f);
        } else {
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DENSITY, Mth.clamp(p.density, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DIFFUSION, Mth.clamp(p.diffusion, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, Mth.clamp(p.gain, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, Mth.clamp(p.gainHF, 0f, 1f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, Mth.clamp(p.decay, 0.1f, 20f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_HFRATIO, Mth.clamp(p.decayHFRatio, 0.1f, 2f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_GAIN, Mth.clamp(p.reflGain, 0f, 3.16f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Mth.clamp(p.reflDelay, 0f, 0.3f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, Mth.clamp(p.lateGain, 0f, 10f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Mth.clamp(p.lateDelay, 0f, 0.1f));
        }
        // Re-binding the effect to the slot is what pushes the new parameters through.
        EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        applied = p;
    }
}
