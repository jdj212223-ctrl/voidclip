package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.VoidClip;
import com.voidclip.client.model.DitherModel;
import com.voidclip.entity.Dither;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Black and white only. Stretches for a frame now and then, as if the picture lost its sync. */
public class DitherRenderer extends MobRenderer<Dither, DitherModel<Dither>> {
    private static final ResourceLocation TEXTURE = VoidClip.id("textures/entity/dither.png");

    public DitherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DitherModel<>(ctx.bakeLayer(DitherModel.LAYER)), 0.6f);
    }

    @Override
    protected void scale(Dither entity, PoseStack pose, float partial) {
        int beat = (entity.tickCount + entity.getId()) % 37;
        float stretch = beat == 0 ? 1.25f : beat == 1 ? 0.92f : 1f;
        pose.scale(1.05f / (float) Math.sqrt(stretch), 1.05f * stretch, 1.05f);
    }

    @Override
    public ResourceLocation getTextureLocation(Dither entity) {
        return TEXTURE;
    }
}
