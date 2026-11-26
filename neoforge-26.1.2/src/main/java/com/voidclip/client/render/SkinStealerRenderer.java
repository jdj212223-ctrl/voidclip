package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.entity.SkinStealer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Someone's skin, someone's name, their arm shape, whatever they're holding, their walk.
 * Nothing is wrong with it until it stops pretending. Then the head goes too far over and the arms stop helping.
 */
public class SkinStealerRenderer extends LivingEntityRenderer<SkinStealer, AvatarRenderState, PlayerModel> {
    private final PlayerModel wide;
    private final PlayerModel slim;

    public static class State extends AvatarRenderState {
        boolean revealed;
        int tick;
        Identifier texture;
        boolean slimArms;
    }

    public SkinStealerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.wide = model;
        this.slim = new Model(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, ctx.getModelSet(), part -> new PlayerModel(part, false)),
                ctx.getEquipmentRenderer()));
        addLayer(new PlayerItemInHandLayer<>(this));
        addLayer(new CustomHeadLayer<>(this, ctx.getModelSet(), ctx.getPlayerSkinRenderCache()));
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new State();
    }

    private static PlayerSkin skin(SkinStealer entity) {
        Minecraft mc = Minecraft.getInstance();
        UUID id = entity.mimic().orElse(mc.player != null ? mc.player.getUUID() : entity.getUUID());
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
    }

    @Override
    public void extractRenderState(SkinStealer entity, AvatarRenderState avatar, float partial) {
        super.extractRenderState(entity, avatar, partial);
        State state = (State) avatar;
        HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partial, itemModelResolver);
        // Holding things the way a player holds them.
        state.rightArmPose = armPose(entity.getMainHandItem());
        state.leftArmPose = armPose(entity.getOffhandItem());
        PlayerSkin skin = skin(entity);
        state.texture = skin.body().texturePath();
        state.slimArms = skin.model() == PlayerModelType.SLIM;
        state.revealed = entity.revealed();
        state.tick = entity.tickCount;
        state.id = entity.getId();
    }

    private static HumanoidModel.ArmPose armPose(ItemStack stack) {
        return stack.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
    }

    @Override
    public void submit(AvatarRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        model = state instanceof State st && st.slimArms ? slim : wide;
        super.submit(state, pose, out, camera);
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        return state instanceof State st && st.texture != null ? st.texture : DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    protected void scale(AvatarRenderState state, PoseStack pose) {
        pose.scale(0.9375f, 0.9375f, 0.9375f); // what the player renderer does
    }

    @Override
    protected void setupRotations(AvatarRenderState state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, bodyRot, scale);
        if (state instanceof State st && st.revealed) {
            int phase = st.tick % 23;
            if (phase < 2) pose.mulPose(Axis.ZP.rotationDegrees(phase == 0 ? 14 : -7));
        }
    }

    private static final class Model extends PlayerModel {
        Model(ModelPart root, boolean slim) {
            super(root, slim);
        }

        @Override
        public void setupAnim(AvatarRenderState s) {
            super.setupAnim(s);
            if (!(s instanceof State e) || !e.revealed) return;
            float age = s.ageInTicks;
            // It doesn't need arms to run.
            rightArm.xRot = Mth.cos(age * 0.9f) * 0.08f;
            leftArm.xRot = -rightArm.xRot;
            rightArm.zRot = 0.12f;
            leftArm.zRot = -0.12f;
            head.zRot = 0.55f + Mth.sin(age * 0.6f) * (e.tick % 31 < 4 ? 0.5f : 0.03f);
            head.yRot += Mth.sin(age * 0.13f) * 0.4f;
        }
    }
}
