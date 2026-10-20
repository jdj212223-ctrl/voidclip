package com.voidclip.client.fx.veil;

import com.voidclip.VoidClip;
import com.voidclip.client.ClientState;
import com.voidclip.client.fx.PostFx;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.post.PostPipeline;
import foundry.veil.api.client.render.post.PostProcessingManager;
import foundry.veil.api.client.render.shader.ShaderManager;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import foundry.veil.platform.VeilEventPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * The Veil side of {@link PostFx}. Every Veil reference in VoidClip lives in this package, and nothing here is
 * touched unless Veil is loaded, so the mod still loads without it.
 * Pipeline: assets/voidclip/pinwheel/post/backrooms.json.
 */
public final class VeilFx {
    private static final ResourceLocation PIPELINE = VoidClip.id("backrooms");
    private static final ResourceLocation BRIGHT = VoidClip.id("backrooms_bright");
    private static final ResourceLocation COMPOSITE = VoidClip.id("backrooms");
    private static boolean listening;
    private static boolean active;

    private VeilFx() {}

    public static void setActive(boolean on) {
        if (on == active || VeilRenderSystem.renderer() == null) return;
        if (!listening) {
            listening = true;
            VeilEventPlatform.INSTANCE.preVeilPostProcessing(VeilFx::uniforms);
        }
        PostProcessingManager post = VeilRenderSystem.renderer().getPostProcessingManager();
        if (on) post.add(PIPELINE);
        else post.remove(PIPELINE);
        active = on;
    }

    private static void uniforms(ResourceLocation name, PostPipeline pipeline, PostPipeline.Context context) {
        if (!PIPELINE.equals(name)) return;
        ShaderManager shaders = VeilRenderSystem.renderer().getShaderManager();
        ShaderProgram bright = shaders.getShader(BRIGHT);
        if (bright != null) bright.getUniformSafe("Threshold").setFloat(PostFx.threshold);

        ShaderProgram c = shaders.getShader(COMPOSITE);
        if (c == null) return;
        Minecraft mc = Minecraft.getInstance();
        // Ticks stop while paused, and so does partial tick, so the screen holds still behind the menu.
        float time = ((ClientState.clientTicks % 72000) + mc.getTimer().getGameTimeDeltaPartialTick(false)) / 20f;
        c.getUniformSafe("Time").setFloat(time);
        c.getUniformSafe("Warp").setFloat(PostFx.warp);
        c.getUniformSafe("Grain").setFloat(PostFx.grain);
        c.getUniformSafe("Chroma").setFloat(PostFx.chroma);
        c.getUniformSafe("Vhs").setFloat(PostFx.vhs);
        c.getUniformSafe("Bloom").setFloat(PostFx.bloom);
        c.getUniformSafe("Saturation").setFloat(PostFx.saturation);
        c.getUniformSafe("Contrast").setFloat(PostFx.contrast);
        c.getUniformSafe("Vignette").setFloat(PostFx.vignette);
        c.getUniformSafe("Tint").setVector(PostFx.tint[0], PostFx.tint[1], PostFx.tint[2]);
    }
}
