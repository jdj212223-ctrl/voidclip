package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.VoidClip;
import com.voidclip.client.model.GauntModel;
import com.voidclip.entity.Apparition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A silhouette in a dark corner. */
public class ApparitionRenderer extends EntityRenderer<Apparition> {
    private static final ResourceLocation TEXTURE = VoidClip.id("textures/entity/apparition.png");
    private static final float[] SCALES = {1.05f, 0.85f, 1.45f, 0.95f};
    private final GauntModel<Apparition> model;

    public ApparitionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new GauntModel<>(ctx.bakeLayer(GauntModel.LAYER));
        this.shadowRadius = 0;
    }

    @Override
    public void render(Apparition e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        float fade = Mth.clamp(Math.min(age / 6f, (e.lifetime - age) / 6f), 0f, 1f);
        int alpha = (int) (fade * 220);
        if (alpha <= 2) return;
        float s = SCALES[Math.floorMod(e.variant, SCALES.length)];
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f - e.getYRot()));
        pose.scale(-s, -s, s);
        pose.translate(0, -1.501, 0);
        model.setupAnim(e, 0, 0, age, 0, 0);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY,
                (alpha << 24) | 0xFFFFFF);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Apparition entity) {
        return TEXTURE;
    }
}
