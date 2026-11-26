package com.voidclip;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class VoidConfig {
    public static final Common COMMON;
    public static final ModConfigSpec COMMON_SPEC;
    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        Pair<Common, ModConfigSpec> common = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = common.getLeft();
        COMMON_SPEC = common.getRight();
        Pair<Client, ModConfigSpec> client = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();
    }

    private VoidConfig() {}

    public static final class Common {
        public final ModConfigSpec.DoubleValue blockTransitionChance;
        public final ModConfigSpec.IntValue sprintTicks;
        public final ModConfigSpec.IntValue stillTicks;
        public final ModConfigSpec.DoubleValue swimChancePerTick;
        public final ModConfigSpec.IntValue noclipCooldown;
        public final ModConfigSpec.DoubleValue levelFunChance;
        public final ModConfigSpec.DoubleValue levelBrickChance;
        public final ModConfigSpec.IntValue brickHatchSeconds;
        public final ModConfigSpec.BooleanValue creativeNoclip;
        public final ModConfigSpec.IntValue stayTraumaTicks;
        public final ModConfigSpec.BooleanValue overworldBleed;
        public final ModConfigSpec.BooleanValue unbreakableWalls;
        public final ModConfigSpec.BooleanValue suppressLightSources;
        public final ModConfigSpec.DoubleValue entitySpawnMultiplier;
        public final ModConfigSpec.BooleanValue skinStealerVoiceMimic;

        Common(ModConfigSpec.Builder b) {
            b.push("noclip");
            blockTransitionChance = b.comment("Chance that stepping into a new block position noclips you.")
                    .defineInRange("blockTransitionChance", 0.00015, 0.0, 1.0);
            sprintTicks = b.comment("Continuous sprint ticks before noclip becomes possible.")
                    .defineInRange("sprintTicks", 20 * 90, 20, Integer.MAX_VALUE);
            stillTicks = b.comment("Ticks of standing perfectly still before noclip becomes possible.")
                    .defineInRange("stillTicks", 20 * 60 * 6, 20, Integer.MAX_VALUE);
            swimChancePerTick = b.comment("Per-tick noclip chance while swimming.")
                    .defineInRange("swimChancePerTick", 1.0 / 9000.0, 0.0, 1.0);
            noclipCooldown = b.comment("Ticks after a noclip before another can happen.")
                    .defineInRange("noclipCooldown", 20 * 60, 0, Integer.MAX_VALUE);
            levelFunChance = b.comment("Chance that noclipping out of Level 0 lands you in Level Fun instead of going deeper.")
                    .defineInRange("levelFunChance", 0.04, 0.0, 1.0);
            levelBrickChance = b.comment("Chance that noclipping out of Level 0.2 lands you in Level Brick instead of going deeper.")
                    .defineInRange("levelBrickChance", 0.03, 0.0, 1.0);
            brickHatchSeconds = b.comment("Seconds in Level Brick before a Noob hatches. Each trauma stack takes 40 s off; never under 240.")
                    .defineInRange("brickHatchSeconds", 540, 90, 36000);
            creativeNoclip = b.comment("Allow creative-mode players to noclip naturally.")
                    .define("creativeNoclip", false);
            b.pop();

            b.push("trauma");
            stayTraumaTicks = b.comment("Ticks spent inside the backrooms per added trauma stack.")
                    .defineInRange("stayTraumaTicks", 20 * 60 * 20, 200, Integer.MAX_VALUE);
            overworldBleed = b.comment("Suppress natural spawning near players who have been inside.")
                    .define("overworldBleed", true);
            b.pop();

            b.push("backrooms");
            unbreakableWalls = b.comment("VoidClip blocks cannot be broken in survival inside the backrooms.")
                    .define("unbreakableWalls", true);
            suppressLightSources = b.comment("Torches and other carried light sources refuse to be placed inside.")
                    .define("suppressLightSources", true);
            entitySpawnMultiplier = b.comment("Multiplier for entity director spawn chances.")
                    .defineInRange("entitySpawnMultiplier", 1.0, 0.0, 20.0);
            b.pop();

            b.push("voice");
            skinStealerVoiceMimic = b.comment("With Simple Voice Chat: Skin-Stealers replay a few seconds of the voice of the player they",
                            "imitate. Needs a short rolling buffer (at most 10 s) of each speaking player's voice inside the",
                            "backrooms, kept in memory only: never written to disk or logs, dropped on disconnect or on leaving",
                            "the backrooms. Players can opt out for their own voice with /voidclip voicemimic off.")
                    .define("skinStealerVoiceMimic", true);
            b.pop();
        }
    }

    public static final class Client {
        public final ModConfigSpec.BooleanValue reduceFlashing;
        public final ModConfigSpec.BooleanValue efxReverb;
        public final ModConfigSpec.BooleanValue discreteEchoes;
        public final ModConfigSpec.BooleanValue distortionShader;
        public final ModConfigSpec.BooleanValue veilEffects;
        public final ModConfigSpec.BooleanValue apparitions;

        Client(ModConfigSpec.Builder b) {
            reduceFlashing = b.comment("Photosensitivity: replace rapid black/white flashing with a slow dark pulse.")
                    .define("reduceFlashing", false);
            efxReverb = b.comment("Apply OpenAL EFX reverb to every sound inside the backrooms.")
                    .define("efxReverb", true);
            discreteEchoes = b.comment("Replay sounds as delayed echoes (long-delay slapback).")
                    .define("discreteEchoes", true);
            distortionShader = b.comment("Slow screen distortion that grows the longer you stay inside.")
                    .define("distortionShader", true);
            veilEffects = b.comment("With Veil installed: fluorescent bloom, film grain, VHS colour bleed, lens warp and per-level",
                            "colour grading instead of the plain distortion. Needs distortionShader. Off while an Iris shaderpack is active.")
                    .define("veilEffects", true);
            apparitions = b.comment("Silhouettes in dark overworld corners.")
                    .define("apparitions", true);
        }
    }
}
