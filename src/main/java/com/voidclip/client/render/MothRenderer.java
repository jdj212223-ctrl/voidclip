package com.voidclip.client.render;

import com.voidclip.VoidClip;
import com.voidclip.client.model.MothModel;
import com.voidclip.entity.Deathmoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MothRenderer extends MobRenderer<Deathmoth, MothModel<Deathmoth>> {
    private static final ResourceLocation TEXTURE = VoidClip.id("textures/entity/deathmoth.png");

    public MothRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MothModel<>(ctx.bakeLayer(MothModel.LAYER)), 0.2f);
    }

    @Override
    public ResourceLocation getTextureLocation(Deathmoth entity) {
        return TEXTURE;
    }
}
