package com.voidclip.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Mob;

/** The shared base for VoidClip's mobs on 26.1: fills a {@link VoidRenderState} for the models. */
public abstract class VoidMobRenderer<T extends Mob, M extends EntityModel<VoidRenderState>> extends MobRenderer<T, VoidRenderState, M> {
    protected VoidMobRenderer(EntityRendererProvider.Context ctx, M model, float shadow) {
        super(ctx, model, shadow);
    }

    @Override
    public VoidRenderState createRenderState() {
        return new VoidRenderState();
    }

    @Override
    public void extractRenderState(T entity, VoidRenderState state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.id = entity.getId();
        state.tick = entity.tickCount;
        state.frozen = entity instanceof com.voidclip.entity.Hound h && h.isFrozen();
    }
}
