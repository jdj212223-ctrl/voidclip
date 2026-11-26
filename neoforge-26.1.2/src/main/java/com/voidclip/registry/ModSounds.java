package com.voidclip.registry;

import com.voidclip.VoidClip;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, VoidClip.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(VoidClip.id(name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HUM = reg("ambient_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTANT_HUM = reg("distant_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHT_BUZZ = reg("light_buzz");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOCLIP_GLITCH = reg("noclip_glitch");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOCLIP_THUD = reg("noclip_thud");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOCLIP_STANDUP = reg("noclip_standup");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_RUSTLE = reg("ui_rustle");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIZZLE = reg("fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BACTERIA_AMBIENT = reg("bacteria_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BACTERIA_GRAB = reg("bacteria_grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> BACTERIA_RIP = reg("bacteria_rip");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTBEAT = reg("heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SMILER_VANISH = reg("smiler_vanish");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLER_SCRAPE = reg("crawler_scrape");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_GROWL = reg("hound_growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTH_FLUTTER = reg("moth_flutter");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHANTOM_WHISPER = reg("phantom_whisper");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOWN_MUSIC = reg("clown_music");
    public static final DeferredHolder<SoundEvent, SoundEvent> THING_BREATH = reg("thing_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> REDACTED_STING = reg("redacted_sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> PIPE_DRIP = reg("pipe_drip");
    public static final DeferredHolder<SoundEvent, SoundEvent> PIPE_FLOW = reg("pipe_flow");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXIT_DOOR = reg("exit_door");
    // 2.0
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIN_STEALER_REVEAL = reg("skin_stealer_reveal");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIBRARIAN_SHUSH = reg("librarian_shush");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_VENT = reg("amb_vent");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_DOOR_FAR = reg("amb_door_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_KNOCK = reg("amb_knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_FOOTSTEPS_FAR = reg("amb_footsteps_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_MURMUR = reg("amb_murmur");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_RELAY = reg("amb_relay");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_PA = reg("amb_pa");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_CREAK = reg("amb_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_LOCKER = reg("amb_locker");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_CART = reg("amb_cart");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_TV = reg("amb_tv");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARTY_MUSIC = reg("party_music");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARTYGOER_GIGGLE = reg("partygoer_giggle");
    // 2.1
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_OOF = reg("amb_oof");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_SERVER = reg("amb_server");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_WASHER = reg("amb_washer");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_PROJECTOR = reg("amb_projector");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOOB_CRACK = reg("noob_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> DITHER_HATCH = reg("dither_hatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DITHER_CHASE = reg("dither_chase");

    private ModSounds() {}
}
