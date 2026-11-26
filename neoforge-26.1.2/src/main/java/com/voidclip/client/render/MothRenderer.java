package com.voidclip.client.render;

import com.voidclip.VoidClip;
import com.voidclip.client.model.MothModel;
import com.voidclip.entity.Deathmoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class MothRenderer extends VoidMobRenderer<Deathmoth, MothModel> {
    private static final Identifier TEXTURE = VoidClip.id("textures/entity/deathmoth.png");

    public MothRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MothModel(ctx.bakeLayer(MothModel.LAYER)), 0.2f);
    }

    @Override
    public Identifier getTextureLocation(VoidRenderState state) {
        return TEXTURE;
    }
}
