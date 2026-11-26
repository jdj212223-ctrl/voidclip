package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.voidclip.VoidClip;
import com.voidclip.entity.Smiler;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/** Just the smile, floating at head height, always turned toward you. */
public class SmilerRenderer extends EntityRenderer<Smiler, SmilerRenderer.State> {
    private static final Identifier FACE = VoidClip.id("textures/entity/smiler_face.png");
    private static final RenderType TYPE = RenderTypes.eyes(FACE);

    public static class State extends EntityRenderState {
        float height;
    }

    public SmilerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Smiler entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.height = entity.getBbHeight();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, state.height * 0.85, 0);
        pose.mulPose(camera.orientation);
        float breathe = 1f + (float) Math.sin(state.ageInTicks * 0.08) * 0.03f;
        // The closer you are, the wider it gets. It never gets taller.
        double d = Math.sqrt(state.distanceToCameraSq);
        float widen = 1f + (float) Math.max(0, (8 - d) / 8) * 0.6f;
        pose.scale(-1.1f * breathe * widen, -0.55f * breathe, 1f);
        out.submitCustomGeometry(pose, TYPE, (p, vc) -> {
            quad(vc, p, false);
            quad(vc, p, true);
        });
        pose.popPose();
        super.submit(state, pose, out, camera);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, boolean back) {
        float[][] v = {{-0.5f, -0.5f, 0, 1}, {0.5f, -0.5f, 1, 1}, {0.5f, 0.5f, 1, 0}, {-0.5f, 0.5f, 0, 0}};
        for (int i = 0; i < 4; i++) {
            float[] c = v[back ? 3 - i : i];
            vc.addVertex(p, c[0], c[1], 0).setColor(255, 255, 255, 255).setUv(c[2], c[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        }
    }
}
