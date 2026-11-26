package com.voidclip.client.fx;

import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.client.ClientState;
import com.voidclip.client.fx.veil.VeilFx;
import com.voidclip.level.BackroomsLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Screen post-processing inside the backrooms. With Veil: bloom, grain, VHS bleed, lens warp and per-level grading
 * ({@link VeilFx}, the only class that touches Veil). Without it: the vanilla "wrongness" tiers.
 * An active Iris shaderpack owns the screen, so neither runs then.
 */
public final class PostFx {
    public static final boolean VEIL = ModList.get().isLoaded("veil");
    private static final boolean IRIS = ModList.get().isLoaded("iris");
    private static final ResourceLocation[] WRONGNESS = {
            VoidClip.id("shaders/post/wrongness_1.json"),
            VoidClip.id("shaders/post/wrongness_2.json"),
            VoidClip.id("shaders/post/wrongness_3.json")
    };
    /** Visit length at which the lens warp is fully grown. */
    private static final float FULL_STAY = 20 * 60 * 30;

    private static int shaderTier;
    private static boolean wasOn;
    private static Method irisApiInstance, irisPackInUse;
    private static boolean irisBroken;

    // Read by VeilFx on the render thread. Eased per tick so level changes fade instead of snapping.
    public static float warp, grain, chroma, vhs, bloom, threshold, saturation, contrast, vignette;
    public static final float[] tint = {1, 1, 1};
    private static final Grade target = new Grade();

    private PostFx() {}

    public static void tick(Minecraft mc) {
        boolean on = ClientState.inBackrooms() && VoidConfig.CLIENT.distortionShader.get() && !irisShaderpack();
        boolean veil = VEIL && VoidConfig.CLIENT.veilEffects.get();
        if (veil) {
            vanilla(mc, 0);
            if (on && !wasOn) snap();
            wasOn = on;
            if (on) ease(ClientState.level, ClientState.visitTicks);
            VeilFx.setActive(on);
            return;
        }
        if (VEIL) VeilFx.setActive(false);
        wasOn = false;
        int tier = 0;
        if (on) {
            long t = ClientState.visitTicks;
            tier = t > 20 * 60 * 30 ? 3 : t > 20 * 60 * 15 ? 2 : t > 20 * 60 * 5 ? 1 : 0;
        }
        vanilla(mc, tier);
    }

    private static void vanilla(Minecraft mc, int tier) {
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

    private static void ease(BackroomsLevel level, long visitTicks) {
        target.set(level);
        float stay = Mth.clamp(visitTicks / FULL_STAY, 0f, 1f);
        // The longer you stay, the less the room holds still. Trauma pushes it along a little.
        float wrong = Mth.clamp(stay + ClientState.stacks * 0.04f, 0f, 1.2f);
        float k = 0.05f;
        warp = Mth.lerp(k, warp, 0.0004f + wrong * wrong * 0.006f);
        grain = Mth.lerp(k, grain, target.grain + wrong * 0.03f);
        chroma = Mth.lerp(k, chroma, 0.0006f + wrong * 0.0025f);
        vhs = Mth.lerp(k, vhs, VoidConfig.CLIENT.reduceFlashing.get() ? 0f : 0.2f + wrong * 0.8f);
        bloom = Mth.lerp(k, bloom, target.bloom);
        threshold = Mth.lerp(k, threshold, target.threshold);
        saturation = Mth.lerp(k, saturation, target.saturation);
        contrast = Mth.lerp(k, contrast, target.contrast);
        vignette = Mth.lerp(k, vignette, target.vignette + wrong * 0.2f);
        for (int i = 0; i < 3; i++) tint[i] = Mth.lerp(k, tint[i], target.tint[i]);
    }

    /** Snap straight to the current level's look (on arrival, so the first frame isn't neutral). */
    public static void snap() {
        warp = grain = chroma = vhs = bloom = vignette = 0;
        threshold = 0.8f;
        saturation = contrast = 1;
        tint[0] = tint[1] = tint[2] = 1;
        if (ClientState.level != null) {
            target.set(ClientState.level);
            bloom = target.bloom;
            threshold = target.threshold;
            saturation = target.saturation;
            contrast = target.contrast;
            vignette = target.vignette;
            grain = target.grain;
            System.arraycopy(target.tint, 0, tint, 0, 3);
        }
    }

    /** True when Iris is rendering with a shaderpack. Reflection keeps Iris a soft dependency. */
    public static boolean irisShaderpack() {
        if (!IRIS || irisBroken) return false;
        try {
            if (irisPackInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApiInstance = api.getMethod("getInstance");
                irisPackInUse = api.getMethod("isShaderPackInUse");
            }
            return (boolean) irisPackInUse.invoke(irisApiInstance.invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            VoidClip.LOGGER.warn("Couldn't ask Iris whether a shaderpack is active; assuming not", e);
            irisBroken = true;
            return false;
        }
    }

    public static void reset() {
        shaderTier = 0;
        wasOn = false;
        snap();
        if (VEIL) VeilFx.setActive(false);
    }

    private static final class Grade {
        final float[] tint = new float[3];
        float saturation, contrast, bloom, threshold, vignette, grain;

        void set(BackroomsLevel level) {
            switch (level) {
                // Sickly fluorescent yellow; the lights bleed.
                case LEVEL_0, LEVEL_37, LEVEL_3999, HUB -> grade(1.07f, 1.0f, 0.74f, 0.82f, 1.04f, 0.55f, 0.72f, 0.3f, 0.04f);
                // Cold, clinical, overexposed. Nothing in it is warm.
                case LEVEL_324 -> grade(0.88f, 0.97f, 1.1f, 0.62f, 1.12f, 0.7f, 0.78f, 0.2f, 0.03f);
                // Deep levels: the colour has gone out of everything.
                case LEVEL_6, LEVEL_7, LEVEL_8, LEVEL_9 -> grade(0.96f, 0.97f, 1.0f, 0.1f, 1.15f, 0.25f, 0.6f, 0.55f, 0.07f);
                // Level !: red.
                case LEVEL_END -> grade(1.3f, 0.55f, 0.5f, 0.55f, 1.18f, 0.45f, 0.6f, 0.5f, 0.06f);
                case LEVEL_999 -> grade(0.85f, 1.08f, 0.85f, 0.7f, 1.08f, 0.35f, 0.7f, 0.45f, 0.05f);
                case LEVEL_1, LEVEL_2, LEVEL_3, LEVEL_4, LEVEL_5 -> grade(1.02f, 1.0f, 0.92f, 0.75f, 1.06f, 0.35f, 0.75f, 0.4f, 0.05f);
                // The yellow, gone off.
                case LEVEL_0_2 -> grade(1.08f, 0.96f, 0.66f, 0.7f, 1.1f, 0.4f, 0.7f, 0.5f, 0.07f);
                // Institutional green-white. The lights are the only warm thing and they aren't.
                case LEVEL_14, LEVEL_52, LEVEL_283 -> grade(0.96f, 1.03f, 0.95f, 0.68f, 1.06f, 0.5f, 0.74f, 0.35f, 0.05f);
                // Night: a nightlight, a parking garage, an airport after the last flight.
                case LEVEL_18, LEVEL_21 -> grade(0.9f, 0.92f, 1.1f, 0.6f, 1.1f, 0.45f, 0.7f, 0.55f, 0.06f);
                // Too bright, too saturated, nothing in it is the colour it should be.
                // Flat noon. No shadows, no warmth, too clean.
                case LEVEL_BRICK -> grade(0.98f, 1.0f, 1.04f, 1.1f, 1.02f, 0.25f, 0.85f, 0.15f, 0.02f);
                case LEVEL_FUN -> grade(1.08f, 1.02f, 0.96f, 1.25f, 1.08f, 0.6f, 0.72f, 0.25f, 0.04f);
                case LEVEL_15 -> grade(0.97f, 1.02f, 1.0f, 0.7f, 1.05f, 0.5f, 0.74f, 0.3f, 0.04f);
                case LEVEL_22, LEVEL_55 -> grade(1.0f, 1.0f, 0.94f, 0.45f, 1.12f, 0.3f, 0.66f, 0.55f, 0.07f);
                case LEVEL_26 -> grade(0.9f, 1.0f, 1.05f, 0.55f, 1.06f, 0.35f, 0.72f, 0.5f, 0.06f);
                case LEVEL_33 -> grade(0.85f, 1.0f, 1.12f, 0.65f, 1.1f, 0.55f, 0.7f, 0.5f, 0.05f);
                case LEVEL_40 -> grade(1.12f, 0.9f, 0.88f, 0.75f, 1.14f, 0.6f, 0.68f, 0.6f, 0.07f);
                case LEVEL_13, LEVEL_19, LEVEL_20, LEVEL_64 -> grade(1.06f, 0.98f, 0.82f, 0.62f, 1.08f, 0.4f, 0.72f, 0.45f, 0.06f);
                default -> grade(1f, 1f, 1f, 0.8f, 1.05f, 0.3f, 0.75f, 0.35f, 0.05f);
            }
        }

        private void grade(float r, float g, float b, float sat, float con, float bl, float thr, float vig, float gr) {
            tint[0] = r;
            tint[1] = g;
            tint[2] = b;
            saturation = sat;
            contrast = con;
            bloom = bl;
            threshold = thr;
            vignette = vig;
            grain = gr;
        }
    }
}
