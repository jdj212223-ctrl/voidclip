package com.voidclip.client.model;

import com.voidclip.VoidClip;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Humanoid, but stretched: arms hang past the knees, legs too long, torso too narrow. */
public class GauntModel<T extends Entity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(VoidClip.id("gaunt"), "main");

    private final ModelPart root, head, body, rightArm, leftArm, rightLeg, leftLeg;

    public GauntModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -8, -3, 6, 8, 6), PartPose.offset(0, -6, 0));
        p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 0).addBox(-3, 0, -1.5f, 6, 14, 3), PartPose.offset(0, -6, 0));
        p.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 18).addBox(-1, -1, -1, 2, 20, 2), PartPose.offset(-4, -5, 0));
        p.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(8, 18).mirror().addBox(-1, -1, -1, 2, 20, 2), PartPose.offset(4, -5, 0));
        p.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(16, 20).addBox(-1.5f, 0, -1.5f, 3, 16, 3), PartPose.offset(-1.6f, 8, 0));
        p.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(28, 20).mirror().addBox(-1.5f, 0, -1.5f, 3, 16, 3), PartPose.offset(1.6f, 8, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float amount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // The head lolls, just slightly, always.
        head.zRot = Mth.sin(age * 0.05f) * 0.08f;
        float swing = Mth.cos(limbSwing * 0.5f) * 1.2f * amount;
        rightLeg.xRot = swing;
        leftLeg.xRot = -swing;
        rightArm.xRot = -swing * 0.3f + Mth.sin(age * 0.07f) * 0.05f;
        leftArm.xRot = swing * 0.3f - Mth.sin(age * 0.07f) * 0.05f;
        rightArm.zRot = 0.05f;
        leftArm.zRot = -0.05f;
        body.xRot = 0.08f;
    }
}
