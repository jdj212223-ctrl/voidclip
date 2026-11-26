package com.voidclip.client.render;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/** For things that are there and are not seen. */
public class NothingRenderer<T extends Entity> extends EntityRenderer<T, EntityRenderState> {
    public NothingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
