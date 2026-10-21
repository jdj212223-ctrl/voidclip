package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.entity.SkinStealer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Someone's skin, someone's name, their arm shape, whatever they're holding, their walk.
 * Nothing is wrong with it until it stops pretending. Then the head goes too far over and the arms stop helping.
 */
public class SkinStealerRenderer extends LivingEntityRenderer<SkinStealer, PlayerModel<SkinStealer>> {
    private final PlayerModel<SkinStealer> wide;
    private final PlayerModel<SkinStealer> slim;

    public SkinStealerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.wide = model;
        this.slim = new Model(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()));
        addLayer(new CustomHeadLayer<>(this, ctx.getModelSet(), ctx.getItemInHandRenderer()));
    }

    private static PlayerSkin skin(SkinStealer entity) {
        Minecraft mc = Minecraft.getInstance();
        UUID id = entity.mimic().orElse(mc.player != null ? mc.player.getUUID() : entity.getUUID());
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
    }

    @Override
    public void render(SkinStealer entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model = skin(entity).model() == PlayerSkin.Model.SLIM ? slim : wide;
        model.crouching = entity.isCrouching();
        // Holding things the way a player holds them.
        model.rightArmPose = armPose(entity.getMainHandItem());
        model.leftArmPose = armPose(entity.getOffhandItem());
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static HumanoidModel.ArmPose armPose(ItemStack stack) {
        return stack.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(SkinStealer entity) {
        return skin(entity).texture();
    }

    @Override
    public Vec3 getRenderOffset(SkinStealer entity, float partial) {
        return entity.isCrouching() ? new Vec3(0, entity.getScale() * -2 / 16.0, 0) : super.getRenderOffset(entity, partial);
    }

    @Override
    protected void scale(SkinStealer entity, PoseStack pose, float partial) {
        pose.scale(0.9375f, 0.9375f, 0.9375f); // what PlayerRenderer does
    }

    @Override
    protected void setupRotations(SkinStealer entity, PoseStack pose, float bob, float yBodyRot, float partial, float scale) {
        super.setupRotations(entity, pose, bob, yBodyRot, partial, scale);
        if (entity.revealed()) {
            int phase = entity.tickCount % 23;
            if (phase < 2) pose.mulPose(Axis.ZP.rotationDegrees(phase == 0 ? 14 : -7));
        }
    }

    private static final class Model extends PlayerModel<SkinStealer> {
        Model(ModelPart root, boolean slim) {
            super(root, slim);
        }

        @Override
        public void setupAnim(SkinStealer e, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, netHeadYaw, headPitch);
            if (!e.revealed()) return;
            // It doesn't need arms to run.
            rightArm.xRot = Mth.cos(age * 0.9f) * 0.08f;
            leftArm.xRot = -rightArm.xRot;
            rightArm.zRot = 0.12f;
            leftArm.zRot = -0.12f;
            head.zRot = 0.55f + Mth.sin(age * 0.6f) * (e.tickCount % 31 < 4 ? 0.5f : 0.03f);
            head.yRot += Mth.sin(age * 0.13f) * 0.4f;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            hat.copyFrom(head);
        }
    }
}
