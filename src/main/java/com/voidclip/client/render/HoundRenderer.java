package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.client.model.HoundModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Hounds, and crawlers (flattened, and only rendered once they're right on top of you). */
public class HoundRenderer<T extends Mob> extends MobRenderer<T, HoundModel<T>> {
    private final ResourceLocation texture;
    private final float sx, sy, sz;
    private final double revealDistance;

    public HoundRenderer(EntityRendererProvider.Context ctx, ResourceLocation texture, float sx, float sy, float sz, double revealDistance) {
        super(ctx, new HoundModel<>(ctx.bakeLayer(HoundModel.LAYER)), 0.4f);
        this.texture = texture;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.revealDistance = revealDistance;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        if (revealDistance > 0) {
            var p = Minecraft.getInstance().player;
            if (p == null || p.distanceToSqr(entity) > revealDistance * revealDistance) return false;
        }
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        pose.scale(sx, sy, sz);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
