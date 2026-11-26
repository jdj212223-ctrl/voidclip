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

public class MothModel extends EntityModel<VoidRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(VoidClip.id("deathmoth"), "main");

    private final ModelPart rightWing, leftWing;

    public MothModel(ModelPart root) {
        super(root);
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -1, -3, 2, 2, 6), PartPose.offset(0, 20, 0));
        p.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 8).addBox(-10, 0, -4, 10, 0, 8), PartPose.offset(-1, 19, 0));
        p.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 16).addBox(0, 0, -4, 10, 0, 8), PartPose.offset(1, 19, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }


    @Override
    public void setupAnim(VoidRenderState entity) {
        super.setupAnim(entity);
        float limbSwing = entity.walkAnimationPos, amount = entity.walkAnimationSpeed, age = entity.ageInTicks;
        float netHeadYaw = entity.yRot, headPitch = entity.xRot;
        float flap = Mth.sin(age * 1.7f) * 0.9f;
        rightWing.zRot = flap;
        leftWing.zRot = -flap;
    }
}
