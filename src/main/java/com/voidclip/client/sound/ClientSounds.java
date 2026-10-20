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

    private static void levelAmbience(Minecraft mc, LocalPlayer player, @Nullable BackroomsLevel level) {
        if (level != BackroomsLevel.LEVEL_2) return;
        // Water in the pipes. There is no water.
        if (RANDOM.nextInt(140) == 0) at(mc, player, ModSounds.PIPE_DRIP.get(), 0.5f, 0.8f + RANDOM.nextFloat() * 0.4f, 8);
        if (RANDOM.nextInt(500) == 0) at(mc, player, ModSounds.PIPE_FLOW.get(), 0.7f, 0.9f, 10);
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
    }
}
