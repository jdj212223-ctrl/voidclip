package com.voidclip.client.sound;

import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.client.ClientState;
import com.voidclip.entity.Clown;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.level.EchoProfile;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Everything that echoes. EFX gives the room its reverb; this class adds the long, discrete returns
 * EFX can't (anything past ~0.4s), the footstep that comes one step late, and the silence outside.
 */
public final class ClientSounds {
    private static final int MAX_PENDING = 64;
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<ResourceLocation, Long> LAST_ECHOED = new HashMap<>();
    private static final Set<Integer> CLOWNS_PLAYING = new HashSet<>();
    private static final RandomSource RANDOM = RandomSource.create();

    @Nullable
    private static HumSoundInstance hum;
    @Nullable
    private static PartyMusicInstance party;
    private static long lastStepTick = -100;
    @Nullable
    private static ResourceLocation lastStep;
    private static boolean lateStepDone = true;

    private record Pending(long due, SoundInstance original, float volume, float pitch, boolean mirror) {}

    private ClientSounds() {}

    public static void onPlay(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || s instanceof VoidSound) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        SoundSource src = s.getSource();
        ResourceLocation loc = s.getLocation();
        boolean ours = loc.getNamespace().equals(VoidClip.MODID);
        boolean ownStep = loc.getPath().endsWith(".step") && nearPlayer(s, player);

        if (ClientState.inBackrooms()) {
            // No music. No wind. No ambience but the hum.
            if (src == SoundSource.MUSIC || src == SoundSource.RECORDS || src == SoundSource.WEATHER
                    || (src == SoundSource.AMBIENT && !ours)) {
                e.setSound(null);
                return;
            }
            if (ownStep) {
                lastStepTick = ClientState.clientTicks;
                lastStep = loc;
                lateStepDone = false;
            }
            scheduleEchoes(s, ClientState.echoProfile);
        } else if (ClientState.inBledOverworld()) {
            // Something left. It took the noise with it.
            if (!ours && (src == SoundSource.AMBIENT || src == SoundSource.WEATHER || src == SoundSource.HOSTILE
                    || src == SoundSource.NEUTRAL || loc.getPath().contains("ambient"))) {
                e.setSound(null);
                return;
            }
            if (src == SoundSource.MUSIC && ClientState.stacks >= 5) {
                e.setSound(null);
                return;
            }
            if (ownStep) scheduleEchoes(s, EchoProfile.OVERWORLD_STEPS);
        }
    }

    private static boolean nearPlayer(SoundInstance s, LocalPlayer p) {
        return !s.isRelative() && Math.abs(s.getX() - p.getX()) < 2 && Math.abs(s.getY() - p.getY()) < 2.5 && Math.abs(s.getZ() - p.getZ()) < 2;
    }

    private static void scheduleEchoes(SoundInstance s, @Nullable EchoProfile p) {
        if (p == null || !VoidConfig.CLIENT.discreteEchoes.get()) return;
        if (s instanceof TickableSoundInstance || s.isLooping()) return;
        if (PENDING.size() >= MAX_PENDING) return;
        Long last = LAST_ECHOED.get(s.getLocation());
        if (last != null && ClientState.clientTicks - last < 2) return;
        LAST_ECHOED.put(s.getLocation(), ClientState.clientTicks);
        for (int i = 0; i < p.tapTicks.length; i++) {
            float wrong = p.pitchWrong == 0 ? 1f : 1f - p.pitchWrong * (0.5f + RANDOM.nextFloat());
            PENDING.add(new Pending(ClientState.clientTicks + p.tapTicks[i], s, p.tapVolumes[i], wrong, p.mirror));
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            PENDING.clear();
            return;
        }
        if (LAST_ECHOED.size() > 256) LAST_ECHOED.clear();

        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (p.due > ClientState.clientTicks) continue;
            it.remove();
            playEcho(mc, p, ear);
        }

        // The footstep after you stop.
        if (ClientState.inBackrooms() && !lateStepDone && lastStep != null && ClientState.clientTicks - lastStepTick == 9) {
            lateStepDone = true;
            mc.getSoundManager().play(new EchoSoundInstance(lastStep, SoundSource.PLAYERS, 0.16f, 0.96f,
                    player.getX(), player.getY(), player.getZ(), SoundInstance.Attenuation.LINEAR, false));
        }

        if (ClientState.inBackrooms()) {
            if (hum == null || !mc.getSoundManager().isActive(hum)) {
                hum = new HumSoundInstance();
                mc.getSoundManager().play(hum);
            }
            levelAmbience(mc, player, ClientState.level);
            if (ClientState.level == BackroomsLevel.LEVEL_FUN && (party == null || !mc.getSoundManager().isActive(party))) {
                party = new PartyMusicInstance();
                mc.getSoundManager().play(party);
            }
            clowns(mc, player);
        } else {
            CLOWNS_PLAYING.clear();
        }
    }

    private static void playEcho(Minecraft mc, Pending p, Vec3 ear) {
        SoundInstance o = p.original;
        float vol;
        float pitch;
        try {
            vol = o.getVolume();
            pitch = o.getPitch();
        } catch (RuntimeException notResolved) {
            vol = 1f;
            pitch = 1f;
        }
        double x = o.getX(), y = o.getY(), z = o.getZ();
        if (p.mirror && !o.isRelative()) {
            // It comes back from the wrong side.
            x = 2 * ear.x - x;
            z = 2 * ear.z - z;
        }
        mc.getSoundManager().play(new EchoSoundInstance(o.getLocation(), o.getSource(), Mth.clamp(vol * p.volume, 0f, 1f),
                Mth.clamp(pitch * p.pitch, 0.5f, 2f), x, y, z, o.getAttenuation(), o.isRelative()));
    }

    /** A sound that happens somewhere else in the level: roughly once every {@code oneIn} ticks, about {@code radius} away. */
    private record Amb(Supplier<SoundEvent> sound, int oneIn, float volume, float pitch, float pitchSpread, double radius) {}

    private static Amb amb(Supplier<? extends SoundEvent> s, int oneIn, float volume, float pitch, double radius) {
        return new Amb(s::get, oneIn, volume, pitch, 0.12f, radius);
    }

    private static final Amb VENT = amb(ModSounds.AMB_VENT, 2400, 0.8f, 1f, 10);
    private static final Amb DOOR = amb(ModSounds.AMB_DOOR_FAR, 3600, 1.6f, 1f, 22);
    private static final Amb STEPS = amb(ModSounds.AMB_FOOTSTEPS_FAR, 5200, 1.4f, 1f, 20);
    private static final Amb MURMUR = amb(ModSounds.AMB_MURMUR, 9000, 1.3f, 1f, 22);
    private static final Amb RELAY = amb(ModSounds.AMB_RELAY, 3000, 0.7f, 1f, 9);
    private static final Amb KNOCK = amb(ModSounds.AMB_KNOCK, 4200, 1.4f, 1f, 16);
    private static final Amb CREAK = amb(ModSounds.AMB_CREAK, 1600, 0.9f, 0.9f, 8);
    private static final Amb LOCKER = amb(ModSounds.AMB_LOCKER, 3600, 1.8f, 1f, 24);
    private static final Amb CART = amb(ModSounds.AMB_CART, 5000, 1.6f, 1f, 26);
    private static final Amb PA = amb(ModSounds.AMB_PA, 4800, 1.8f, 1f, 14);
    private static final Amb TV = amb(ModSounds.AMB_TV, 3000, 0.9f, 1f, 10);
    private static final Amb DRIP = amb(ModSounds.PIPE_DRIP, 140, 0.5f, 1f, 8);
    private static final Amb FLOW = amb(ModSounds.PIPE_FLOW, 500, 0.7f, 0.9f, 10);
    private static final Amb OOF = amb(ModSounds.AMB_OOF, 2600, 1.6f, 1f, 26);
    private static final Amb SERVER = amb(ModSounds.AMB_SERVER, 1800, 0.6f, 1f, 6);
    private static final Amb WASHER = amb(ModSounds.AMB_WASHER, 900, 1.0f, 1f, 12);
    private static final Amb PROJECTOR = amb(ModSounds.AMB_PROJECTOR, 1400, 0.8f, 1f, 16);
    private static final Amb[] NONE = {};

    /** Never music. Just the building, doing things in rooms you aren't in. */
    private static Amb[] ambience(BackroomsLevel level) {
        return switch (level) {
            case LEVEL_0, LEVEL_3999 -> new Amb[]{VENT, DOOR, STEPS, RELAY, MURMUR};
            case LEVEL_0_2 -> new Amb[]{VENT, DOOR, STEPS, RELAY, KNOCK, DRIP};
            case LEVEL_1 -> new Amb[]{DOOR, STEPS, RELAY};
            case LEVEL_2 -> new Amb[]{DRIP, FLOW, VENT};
            case LEVEL_3 -> new Amb[]{RELAY, VENT, STEPS};
            case LEVEL_4, LEVEL_11 -> new Amb[]{VENT, RELAY, DOOR, MURMUR};
            case LEVEL_5 -> new Amb[]{DOOR, KNOCK, STEPS, TV};
            case LEVEL_13 -> new Amb[]{KNOCK, TV, DOOR, STEPS, MURMUR};
            case LEVEL_14 -> new Amb[]{VENT, CART, DOOR, RELAY, MURMUR};
            case LEVEL_18 -> new Amb[]{CREAK, STEPS, DOOR};
            case LEVEL_19 -> new Amb[]{CREAK, STEPS, KNOCK};
            case LEVEL_20 -> new Amb[]{DOOR, STEPS, DRIP, RELAY};
            case LEVEL_21 -> new Amb[]{PA, STEPS, CART, MURMUR};
            case LEVEL_52 -> new Amb[]{LOCKER, STEPS, DOOR, MURMUR};
            case LEVEL_64 -> new Amb[]{CART, STEPS, PA, VENT};
            case LEVEL_283 -> new Amb[]{DOOR, MURMUR, RELAY};
            case LEVEL_FUN -> new Amb[]{DOOR, STEPS, MURMUR};
            case LEVEL_BRICK -> new Amb[]{OOF, SERVER};
            case LEVEL_15 -> new Amb[]{WASHER, DOOR, STEPS, RELAY};
            case LEVEL_22 -> new Amb[]{STEPS, DOOR, KNOCK, DRIP};
            case LEVEL_26 -> new Amb[]{DRIP, FLOW, VENT, MURMUR};
            case LEVEL_33 -> new Amb[]{SERVER, RELAY, VENT};
            case LEVEL_40 -> new Amb[]{PROJECTOR, CREAK, MURMUR};
            case LEVEL_55 -> new Amb[]{FLOW, DRIP, STEPS, RELAY};
            case LEVEL_37 -> new Amb[]{DRIP, VENT};
            case LEVEL_188 -> new Amb[]{STEPS, CREAK};
            case HUB -> new Amb[]{DOOR, KNOCK};
            default -> NONE; // the deep levels, and 324: nothing at all
        };
    }

    private static void levelAmbience(Minecraft mc, LocalPlayer player, @Nullable BackroomsLevel level) {
        if (level == null) return;
        for (Amb a : ambience(level)) {
            if (RANDOM.nextInt(a.oneIn) != 0) continue;
            float pitch = a.pitch * (1f + (RANDOM.nextFloat() - 0.5f) * a.pitchSpread);
            at(mc, player, a.sound.get(), a.volume, pitch, a.radius);
        }
    }

    public static void at(Minecraft mc, LocalPlayer player, SoundEvent sound, float vol, float pitch, double radius) {
        double a = RANDOM.nextDouble() * Math.PI * 2;
        double d = radius * (0.4 + RANDOM.nextDouble() * 0.6);
        SoundInstance s = new EchoSoundInstance(sound.getLocation(), SoundSource.AMBIENT, vol, pitch,
                player.getX() + Math.cos(a) * d, player.getEyeY() + 1, player.getZ() + Math.sin(a) * d,
                SoundInstance.Attenuation.LINEAR, false);
        mc.getSoundManager().play(s);
        scheduleEchoes(s, ClientState.echoProfile);
    }

    private static void clowns(Minecraft mc, LocalPlayer player) {
        if (ClientState.clientTicks % 10 != 0 || mc.level == null) return;
        CLOWNS_PLAYING.removeIf(id -> mc.level.getEntity(id) == null);
        for (Clown c : mc.level.getEntitiesOfClass(Clown.class, player.getBoundingBox().inflate(32))) {
            if (CLOWNS_PLAYING.add(c.getId())) mc.getSoundManager().play(new ClownMusicInstance(c));
        }
    }

    /** Opening a bag in a room this size is loud. */
    public static void rustle(float pitch) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || !ClientState.inBackrooms()) return;
        SoundInstance s = new EchoSoundInstance(ModSounds.UI_RUSTLE.get().getLocation(), SoundSource.PLAYERS, 0.6f, pitch,
                p.getX(), p.getY() + 1, p.getZ(), SoundInstance.Attenuation.LINEAR, false);
        mc.getSoundManager().play(s);
        scheduleEchoes(s, ClientState.echoProfile);
    }

    public static void reset() {
        PENDING.clear();
        LAST_ECHOED.clear();
        CLOWNS_PLAYING.clear();
        hum = null;
        party = null;
    }
}
