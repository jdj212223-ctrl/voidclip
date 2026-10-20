package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.entity.SkinStealer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.UUID;

/** A player. Someone's skin, someone's name. The head turns too far. The arms don't swing. */
public class SkinStealerRenderer extends LivingEntityRenderer<SkinStealer, PlayerModel<SkinStealer>> {
    public SkinStealerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WrongModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(SkinStealer entity) {
        Minecraft mc = Minecraft.getInstance();
        UUID id = entity.mimic().orElse(mc.player != null ? mc.player.getUUID() : entity.getUUID());
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        return info != null ? info.getSkin().texture() : DefaultPlayerSkin.get(id).texture();
    }

    @Override
    protected void setupRotations(SkinStealer entity, PoseStack pose, float bob, float yBodyRot, float partial, float scale) {
        super.setupRotations(entity, pose, bob, yBodyRot, partial, scale);
        int phase = entity.tickCount % 53;
        if (phase < 3) pose.mulPose(Axis.ZP.rotationDegrees(phase == 1 ? 18 : -9));
    }

    @Override
    protected boolean shouldShowName(SkinStealer entity) {
        return entity.hasCustomName() && entity == entityRenderDispatcher.crosshairPickEntity;
    }

    private static final class WrongModel extends PlayerModel<SkinStealer> {
        WrongModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(SkinStealer e, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
            super.setupAnim(e, limbSwing * 0.55f, Math.min(1f, amount * 1.8f), age, netHeadYaw, headPitch);
            rightArm.xRot = 0;
            leftArm.xRot = 0;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            int snap = e.tickCount % 140;
            if (snap > 120) head.yRot += Mth.PI * Mth.clamp((snap - 120) / 4f, 0f, 1f);
            head.zRot = Mth.sin(age * 0.6f) * (e.tickCount % 31 < 4 ? 0.6f : 0.02f);
            hat.copyFrom(head);
        }
    }
}
