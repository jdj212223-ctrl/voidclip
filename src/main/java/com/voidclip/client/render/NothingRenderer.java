package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.VoidClip;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** For things that are there and are not seen. */
public class NothingRenderer<T extends Entity> extends EntityRenderer<T> {
    public NothingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return VoidClip.id("textures/entity/apparition.png");
    }
}
