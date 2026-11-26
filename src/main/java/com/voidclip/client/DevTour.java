package com.voidclip.client;

import com.voidclip.VoidClip;
import com.voidclip.entity.SkinStealer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Development only, and only with -Dvoidclip.tour (./gradlew runClient -Ptour): makes a fresh world, walks through the
 * new levels, has a Skin-Stealer learn how you walk and then wear you, hits it, takes screenshots of all of it into
 * run/screenshots, and quits. Does nothing at all in a normal game.
 */
@EventBusSubscriber(modid = VoidClip.MODID, value = Dist.CLIENT)
public final class DevTour {
    private static final String MODE = System.getProperty("voidclip.tour");
    private static final List<Runnable> STEPS = new ArrayList<>();
    private static int step, wait;
    private static boolean creating;
    // the scripted walk
    private static int walkTicks;
    private static float walkTurn;

    private DevTour() {}

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void cmd(String c) {
        STEPS.add(() -> {
            VoidClip.LOGGER.info("[tour] /{}", c);
            mc().player.connection.sendCommand(c);
        });
    }

    private static void pause(int ticks) {
        STEPS.add(() -> wait = ticks);
    }

    private static void look(float yaw, float pitch) {
        STEPS.add(() -> {
            mc().player.setYRot(yaw);
            mc().player.setXRot(pitch);
        });
    }

    private static void shot(String name) {
        STEPS.add(() -> {
            Minecraft mc = mc();
            mc.options.hideGui = true;
            wait = 2;
        });
        STEPS.add(() -> {
            Minecraft mc = mc();
            Screenshot.grab(mc.gameDirectory, "voidclip-" + name + ".png", mc.getMainRenderTarget(),
                    msg -> VoidClip.LOGGER.info("[tour] screenshot {}: {}", name, msg.getString()));
            mc.options.hideGui = false;
        });
    }

    private static void walk(int ticks) {
        STEPS.add(() -> {
            walkTicks = ticks;
            wait = ticks;
        });
    }

    private static void faceStealer() {
        STEPS.add(() -> {
            SkinStealer s = nearest();
            if (s == null) return;
            Vec3 d = s.getEyePosition().subtract(mc().player.getEyePosition());
            mc().player.setYRot((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f);
            mc().player.setXRot((float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG));
        });
    }

    private static void hitStealer() {
        STEPS.add(() -> {
            SkinStealer s = nearest();
            if (s == null) {
                VoidClip.LOGGER.info("[tour] no Skin-Stealer to hit");
                return;
            }
            VoidClip.LOGGER.info("[tour] hitting the Skin-Stealer at {} blocks", String.format("%.1f", s.distanceTo(mc().player)));
            mc().gameMode.attack(mc().player, s);
            mc().player.swing(InteractionHand.MAIN_HAND);
        });
    }

    private static void camera(CameraType t) {
        STEPS.add(() -> mc().options.setCameraType(t));
    }

    private static SkinStealer nearest() {
        return mc().level.getEntitiesOfClass(SkinStealer.class, mc().player.getBoundingBox().inflate(48)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mc().player))).orElse(null);
    }

    static {
        if (MODE != null) {
            pause(80);
            cmd("gamemode survival");
            cmd("effect give @s minecraft:resistance infinite 255 true");
            cmd("effect give @s minecraft:saturation infinite 255 true");
            cmd("gamerule sendCommandFeedback true");
            for (String level : new String[]{"15", "22", "26", "33", "40", "55"}) {
                cmd("voidclip goto " + level);
                pause(160);
                look(0, 4);
                pause(10);
                shot("level_" + level);
                if (level.equals("22")) {
                    look(0, -55);
                    pause(5);
                    shot("level_22_up");
                }
            }
            // The Skin-Stealer: first it watches how you move.
            // Level 324: wide open, bright, nothing else lives there. Somewhere you can see it coming.
            cmd("voidclip goto 324");
            cmd("gamemode survival");
            pause(120);
            walk(500);
            cmd("voidclip mimic info");
            cmd("voidclip mimic spawn");
            pause(60);
            faceStealer();
            pause(2);
            shot("mimic_arrives");
            pause(140);
            faceStealer();
            pause(2);
            shot("mimic_waits_with_you");
            camera(CameraType.THIRD_PERSON_BACK);
            pause(3);
            shot("mimic_which_one_is_you");
            camera(CameraType.FIRST_PERSON);
            cmd("voidclip mimic info");
            // Now hit it.
            faceStealer();
            pause(1);
            hitStealer();
            pause(5);
            shot("mimic_flinches");
            cmd("voidclip mimic info");
            pause(15);
            faceStealer();
            pause(1);
            shot("mimic_backs_off");
            pause(30);
            cmd("voidclip mimic info");
            // And its voice, with a made-up voice standing in for yours.
            cmd("voidclip mimic testvoice");
            pause(120);
            cmd("voidclip mimic info");
            // Walk off: it follows the way you do.
            walk(200);
            faceStealer();
            pause(2);
            shot("mimic_follows");
            cmd("voidclip mimic info");
            pause(40);
            STEPS.add(() -> {
                VoidClip.LOGGER.info("[tour] done");
                mc().stop();
            });
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (MODE == null) return;
        Minecraft mc = mc();
        if (mc.level == null || mc.player == null) {
            if (!creating && mc.screen instanceof TitleScreen) {
                creating = true;
                String name = "tour-" + System.currentTimeMillis();
                LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(20261126L, false, false),
                        WorldPresets::createNormalWorldDimensions, mc.screen);
            }
            return;
        }
        // The window losing focus (or a stray key) must not pause the tour.
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (walkTicks > 0) driveWalk(mc);
        if (wait > 0) {
            wait--;
            return;
        }
        if (step < STEPS.size()) STEPS.get(step++).run();
    }

    /** Walks like someone exploring: forward, turning, a sprint, a jump now and then, a stop to look around. */
    private static void driveWalk(Minecraft mc) {
        walkTicks--;
        int t = walkTicks;
        boolean stopped = t % 160 > 130;
        mc.options.keyUp.setDown(!stopped && walkTicks > 0);
        mc.options.keySprint.setDown(t % 160 < 50);
        mc.options.keyJump.setDown(!stopped && t % 37 == 0);
        mc.options.keyLeft.setDown(t % 90 > 80);
        if (t % 45 == 0) walkTurn = (float) (Math.random() * 16 - 8);
        if (mc.player.horizontalCollision) walkTurn = 12;
        mc.player.setYRot(mc.player.getYRot() + (stopped ? walkTurn * 0.6f : walkTurn * 0.3f));
        if (walkTicks == 0) {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.keyLeft.setDown(false);
        }
    }
}
