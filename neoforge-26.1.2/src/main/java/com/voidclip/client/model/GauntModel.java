package com.voidclip.client.model;

import com.voidclip.VoidClip;
import net.minecraft.client.model.EntityModel;
import com.voidclip.client.render.VoidRenderState;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Humanoid, but wrong in ways you notice late: a neck, a head a little too small and too high, shoulders that
 * slope, arms that hang past the knees, legs too long. It doesn't sway or breathe. The head doesn't follow you,
 * it jumps to you. The arms never swing.
 */
public class GauntModel extends EntityModel<VoidRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(VoidClip.id("gaunt"), "main");

    private final ModelPart neck, head, body, rightArm, leftArm, rightLeg, leftLeg;

    public GauntModel(ModelPart root) {
        super(root);
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        PartDefinition neck = p.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(44, 0).addBox(-1, -3, -1, 2, 3, 2),
                PartPose.offset(0, -6, 0));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -8, -3, 6, 8, 6), PartPose.offset(0, -2.5f, 0));
        p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 0).addBox(-3, 0, -1.5f, 6, 14, 3), PartPose.offset(0, -6, 0));
        p.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 18).addBox(-1, -1, -1, 2, 24, 2), PartPose.offset(-4, -4.5f, 0));
        p.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(8, 18).mirror().addBox(-1, -1, -1, 2, 24, 2), PartPose.offset(4, -4.5f, 0));
        p.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(16, 20).addBox(-1.5f, 0, -1.5f, 3, 16, 3), PartPose.offset(-1.6f, 8, 0));
        p.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(28, 20).mirror().addBox(-1.5f, 0, -1.5f, 3, 16, 3), PartPose.offset(1.6f, 8, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }


    @Override
    public void setupAnim(VoidRenderState entity) {
        super.setupAnim(entity);
        float limbSwing = entity.walkAnimationPos, amount = entity.walkAnimationSpeed, age = entity.ageInTicks;
        float netHeadYaw = entity.yRot, headPitch = entity.xRot;
        // Not smooth tracking: the head holds an angle, then is suddenly at the next one.
        float step = 25f;
        head.yRot = Math.round(netHeadYaw / step) * step * Mth.DEG_TO_RAD;
        head.xRot = Math.round(headPitch / step) * step * Mth.DEG_TO_RAD;
        head.zRot = 0;
        neck.xRot = 0.12f;
        // Every so often, for two ticks, the head goes over too far. Then it's back as if it never moved.
        int phase = (entity.id * 37 + entity.tick) % 211;
        if (phase < 2) head.zRot = phase == 0 ? 0.6f : 0.35f;

        // Stiff-legged. The arms hang and do nothing at all.
        float swing = Mth.cos(limbSwing * 0.45f) * 0.6f * amount;
        rightLeg.xRot = swing;
        leftLeg.xRot = -swing;
        rightArm.xRot = 0;
        leftArm.xRot = 0;
        rightArm.zRot = 0.04f;
        leftArm.zRot = -0.04f;
        // Shoulders slope; the body leans a little forward over the legs, always.
        body.xRot = 0.1f;
        rightArm.z = 0.8f;
        leftArm.z = 0.8f;
    }
}
