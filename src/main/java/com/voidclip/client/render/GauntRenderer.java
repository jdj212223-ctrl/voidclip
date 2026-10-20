package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.client.model.GauntModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

public class GauntRenderer<T extends Mob> extends MobRenderer<T, GauntModel<T>> {
    private final ResourceLocation texture;
    private final float scale;
    private final boolean ghost;

    public GauntRenderer(EntityRendererProvider.Context ctx, ResourceLocation texture, float scale, boolean ghost) {
        super(ctx, new GauntModel<>(ctx.bakeLayer(GauntModel.LAYER)), 0f);
        this.texture = texture;
        this.scale = scale;
        this.ghost = ghost;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        pose.scale(scale, scale, scale);
    }

    /** Ghosts render through vanilla's translucent "invisible but visible" path. */
    @Override
    protected boolean isBodyVisible(T entity) {
        return !ghost && super.isBodyVisible(entity);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
