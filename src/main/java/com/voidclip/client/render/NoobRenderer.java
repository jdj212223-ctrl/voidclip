package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.VoidClip;
import com.voidclip.entity.Noob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Default colours, default pose. It doesn't breathe or sway. Near the end it shakes, and its texture splits. */
public class NoobRenderer extends HumanoidMobRenderer<Noob, HumanoidModel<Noob>> {
    private static final ResourceLocation TEXTURE = VoidClip.id("textures/entity/noob.png");
    private static final ResourceLocation CRACKED = VoidClip.id("textures/entity/noob_cracked.png");

    public NoobRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Still(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public void render(Noob entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        if (entity.cracking()) {
            float shake = 0.02f + 0.08f * (1f - Math.min(1f, entity.crack() / 100f));
            pose.translate((entity.getRandom().nextFloat() - 0.5f) * shake, 0, (entity.getRandom().nextFloat() - 0.5f) * shake);
        }
        super.render(entity, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Noob entity) {
        return entity.cracking() ? CRACKED : TEXTURE;
    }

    private static final class Still extends HumanoidModel<Noob> {
        Still(net.minecraft.client.model.geom.ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(Noob e, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
            super.setupAnim(e, 0, 0, 0, e.uneasy() ? netHeadYaw : 0, e.uneasy() ? headPitch : 0);
            rightArm.xRot = 0;
            leftArm.xRot = 0;
            rightArm.zRot = 0;
            leftArm.zRot = 0;
            hat.visible = false;
        }
    }
}
