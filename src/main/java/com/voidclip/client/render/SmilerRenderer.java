package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.voidclip.VoidClip;
import com.voidclip.entity.Smiler;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Just the smile, floating at head height, always turned toward you. */
public class SmilerRenderer extends EntityRenderer<Smiler> {
    private static final ResourceLocation FACE = VoidClip.id("textures/entity/smiler_face.png");

    public SmilerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public void render(Smiler entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() * 0.85, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float breathe = 1f + (float) Math.sin((entity.tickCount + partial) * 0.08) * 0.03f;
        // The closer you are, the wider it gets. It never gets taller.
        var cam = entityRenderDispatcher.camera;
        double d = cam == null ? 16 : Math.sqrt(entity.distanceToSqr(cam.getPosition()));
        float widen = 1f + (float) Math.max(0, (8 - d) / 8) * 0.6f;
        pose.scale(-1.1f * breathe * widen, -0.55f * breathe, 1f);
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(FACE));
        quad(vc, p, m, false);
        quad(vc, p, m, true);
        pose.popPose();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, Matrix4f m, boolean back) {
        float[][] v = {{-0.5f, -0.5f, 0, 1}, {0.5f, -0.5f, 1, 1}, {0.5f, 0.5f, 1, 0}, {-0.5f, 0.5f, 0, 0}};
        for (int i = 0; i < 4; i++) {
            float[] c = v[back ? 3 - i : i];
            vc.addVertex(m, c[0], c[1], 0).setColor(255, 255, 255, 255).setUv(c[2], c[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Smiler entity) {
        return FACE;
    }
}
