package com.voidclip.client.model;

import com.voidclip.VoidClip;
import com.voidclip.entity.Hound;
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

/** Low, long, all spine. Used for hounds and (flattened) crawlers. */
public class HoundModel extends EntityModel<VoidRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(VoidClip.id("hound"), "main");

    private final ModelPart head, legFR, legFL, legBR, legBL;

    public HoundModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.legFR = root.getChild("leg_fr");
        this.legFL = root.getChild("leg_fl");
        this.legBR = root.getChild("leg_br");
        this.legBL = root.getChild("leg_bl");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -8, 6, 6, 16), PartPose.offset(0, 13, 0));
        p.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 22).addBox(-3, -3, -8, 6, 6, 8), PartPose.offset(0, 12, -8));
        p.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(32, 22).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(-2.5f, 13, -6));
        p.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(40, 22).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(2.5f, 13, -6));
        p.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(48, 22).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(-2.5f, 13, 6));
        p.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(56, 22).addBox(-1, 0, -1, 2, 11, 2), PartPose.offset(2.5f, 13, 6));
        return LayerDefinition.create(mesh, 64, 64);
    }


    @Override
    public void setupAnim(VoidRenderState entity) {
        super.setupAnim(entity);
        float limbSwing = entity.walkAnimationPos, amount = entity.walkAnimationSpeed, age = entity.ageInTicks;
        float netHeadYaw = entity.yRot, headPitch = entity.xRot;
        boolean frozen = entity.frozen;
        if (!frozen) {
            head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD + 0.15f;
        }
        float s = Mth.cos(limbSwing * 0.9f) * 1.3f * amount;
        legFR.xRot = s;
        legBL.xRot = s;
        legFL.xRot = -s;
        legBR.xRot = -s;
    }
}
