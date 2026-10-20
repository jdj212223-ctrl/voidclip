package com.voidclip.client.fx;

import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.client.ClientState;
import com.voidclip.client.sound.ClientSounds;
import com.voidclip.client.sound.EchoSoundInstance;
import com.voidclip.entity.Apparition;
import com.voidclip.entity.BackroomsMonster;
import com.voidclip.registry.ModEntities;
import com.voidclip.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The stacking, persistent after-effects. Plus the slow wrongness that builds inside. */
public final class TraumaFx {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final List<Apparition> APPARITIONS = new ArrayList<>();
    private static final ResourceLocation[] WRONGNESS = {
            VoidClip.id("shaders/post/wrongness_1.json"),
            VoidClip.id("shaders/post/wrongness_2.json"),
            VoidClip.id("shaders/post/wrongness_3.json")
    };
    private static int nextApparitionId = -1_000_000;
    private static int shaderTier;

    /** Remaining ticks of a fluorescent flicker. */
    public static int flicker;

    private TraumaFx() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) return;
        int stacks = ClientState.stacks;
        boolean overworld = level.dimension() == Level.OVERWORLD;

        if (flicker > 0) flicker--;
        else if (stacks >= 5 && RANDOM.nextInt(Math.max(60, 900 - (stacks - 5) * 200)) == 0) startFlicker(mc);
        else if (ClientState.level == com.voidclip.level.BackroomsLevel.LEVEL_3 && RANDOM.nextInt(220) == 0) startFlicker(mc);

        if (stacks >= 2 && RANDOM.nextInt(20 * 150) == 0) flashback(mc, player);

        if (ClientState.inBledOverworld()) {
            // No weather after. The sky is just there.
            level.setRainLevel(0);
            level.setThunderLevel(0);
            if (RANDOM.nextInt(20 * 150) == 0) {
                ClientSounds.at(mc, player, ModSounds.DISTANT_HUM.get(), 0.35f, 0.9f + RANDOM.nextFloat() * 0.1f, 12);
            }
            if (overworld && VoidConfig.CLIENT.apparitions.get()) {
                int odds = stacks >= 3 ? 20 * 40 : 20 * 180;
                if (RANDOM.nextInt(odds) == 0) spawnApparition(level, player, stacks >= 3);
            }
        }
        APPARITIONS.removeIf(a -> {
            if (a.isRemoved()) return true;
            if (BackroomsMonster.isLookingAt(player, a, 0.97)) {
                a.discard();
                return true;
            }
            return false;
        });

        shader(mc);
    }

    private static void startFlicker(Minecraft mc) {
        flicker = 3 + RANDOM.nextInt(6);
        mc.getSoundManager().play(new EchoSoundInstance(ModSounds.LIGHT_BUZZ.get().getLocation(), SoundSource.AMBIENT,
                0.25f, 1f, 0, 0, 0, SoundInstance.Attenuation.NONE, true));
    }

    private static void flashback(Minecraft mc, LocalPlayer player) {
        SoundEvent[] pool = {ModSounds.NOCLIP_THUD.get(), ModSounds.BACTERIA_AMBIENT.get(), ModSounds.PHANTOM_WHISPER.get(),
                ModSounds.HOUND_GROWL.get(), ModSounds.BACTERIA_GRAB.get()};
        SoundEvent s = pool[RANDOM.nextInt(pool.length)];
        Vec3 behind = player.position().subtract(player.getLookAngle().multiply(4, 0, 4));
        mc.getSoundManager().play(new EchoSoundInstance(s.getLocation(), SoundSource.HOSTILE, 0.35f, 0.9f,
                behind.x, player.getEyeY(), behind.z, SoundInstance.Attenuation.LINEAR, false));
    }

    private static void spawnApparition(ClientLevel level, LocalPlayer player, boolean any) {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        double baseYaw = Math.atan2(look.z, look.x);
        for (int attempt = 0; attempt < 24; attempt++) {
            // Corner of your eye: off to one side, never dead ahead.
            double side = (RANDOM.nextBoolean() ? 1 : -1) * Math.toRadians(55 + RANDOM.nextInt(55));
            double d = 8 + RANDOM.nextDouble() * 14;
            double x = player.getX() + Math.cos(baseYaw + side) * d;
            double z = player.getZ() + Math.sin(baseYaw + side) * d;
            for (int dy = 3; dy >= -4; dy--) {
                BlockPos p = BlockPos.containing(x, player.getY() + dy, z);
                if (!level.getBlockState(p.below()).isSolid() || !level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()) continue;
                int sky = level.getBrightness(LightLayer.SKY, p) - level.getSkyDarken();
                if (level.getBrightness(LightLayer.BLOCK, p) > 3 || sky > 3) break;
                Apparition a = ModEntities.APPARITION.get().create(level);
                if (a == null) return;
                a.setId(nextApparitionId--);
                float yaw = (float) Math.toDegrees(Math.atan2(player.getZ() - z, player.getX() - x)) - 90f;
                a.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0f);
                a.variant = any ? RANDOM.nextInt(4) : 0;
                a.lifetime = 20 + RANDOM.nextInt(40);
                level.addEntity(a);
                APPARITIONS.add(a);
                return;
            }
        }
    }

    private static void shader(Minecraft mc) {
        int tier = 0;
        if (ClientState.inBackrooms() && VoidConfig.CLIENT.distortionShader.get()) {
            long t = ClientState.visitTicks;
            tier = t > 20 * 60 * 30 ? 3 : t > 20 * 60 * 15 ? 2 : t > 20 * 60 * 5 ? 1 : 0;
        }
        PostChain current = mc.gameRenderer.currentEffect();
        boolean ours = current != null && current.getName().startsWith(VoidClip.MODID + ":");
        if (tier == 0) {
            if (ours) mc.gameRenderer.shutdownEffect();
            shaderTier = 0;
            return;
        }
        if (tier != shaderTier || current == null) {
            mc.gameRenderer.loadEffect(WRONGNESS[tier - 1]);
            shaderTier = tier;
        }
    }

    public static void reset() {
        APPARITIONS.clear();
        flicker = 0;
        shaderTier = 0;
    }
}
