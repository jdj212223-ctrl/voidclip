package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidclip.VoidClip;
import com.voidclip.entity.Noob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import java.util.concurrent.ThreadLocalRandom;

/** Default colours, default pose. It doesn't breathe or sway. Near the end it shakes, and its texture splits. */
public class NoobRenderer extends HumanoidMobRenderer<Noob, VoidRenderState, HumanoidModel<VoidRenderState>> {
    private static final Identifier TEXTURE = VoidClip.id("textures/entity/noob.png");
    private static final Identifier CRACKED = VoidClip.id("textures/entity/noob_cracked.png");

    public NoobRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Still(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public VoidRenderState createRenderState() {
        return new VoidRenderState();
    }

    @Override
    public void extractRenderState(Noob entity, VoidRenderState s, float partial) {
        super.extractRenderState(entity, s, partial);
        s.ghost = entity.cracking();
        s.extra = entity.crack();
        s.frozen = !entity.uneasy();
    }

    @Override
    public void submit(VoidRenderState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        if (s.ghost) {
            float shake = 0.02f + 0.08f * (1f - Math.min(1f, s.extra / 100f));
            ThreadLocalRandom r = ThreadLocalRandom.current();
            pose.translate((r.nextFloat() - 0.5f) * shake, 0, (r.nextFloat() - 0.5f) * shake);
        }
        super.submit(s, pose, out, camera);
        pose.popPose();
    }

    @Override
    public Identifier getTextureLocation(VoidRenderState s) {
        return s.ghost ? CRACKED : TEXTURE;
    }

    private static final class Still extends HumanoidModel<VoidRenderState> {
        Still(net.minecraft.client.model.geom.ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(VoidRenderState s) {
            s.walkAnimationPos = 0;
            s.walkAnimationSpeed = 0;
            s.ageInTicks = 0;
            if (s.frozen) {
                s.yRot = 0;
                s.xRot = 0;
            }
            super.setupAnim(s);
            rightArm.xRot = 0;
            leftArm.xRot = 0;
            rightArm.zRot = 0;
            leftArm.zRot = 0;
            hat.visible = false;
        }
    }
}
