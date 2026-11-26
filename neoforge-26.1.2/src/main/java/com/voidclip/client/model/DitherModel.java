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
 * The Dither: a tall narrow block of a body, a head set off to one side, six arms stacked down its sides and
 * two long legs. Every part slips a pixel or two out of place for a frame at a time, like a bad video signal.
 */
public class DitherModel extends EntityModel<VoidRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(VoidClip.id("dither"), "main");

    private final ModelPart body, head, rightLeg, leftLeg;
    private final ModelPart[] arms = new ModelPart[6];

    public DitherModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        for (int i = 0; i < 6; i++) arms[i] = body.getChild("arm_" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        PartDefinition body = p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -24, -2, 6, 24, 4),
                PartPose.offset(0, 0, 0));
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(20, 0).addBox(-3.5f, -7, -3.5f, 7, 7, 7),
                PartPose.offsetAndRotation(1.5f, -24, 0, 0, 0, 0.18f));
        for (int i = 0; i < 6; i++) {
            boolean right = i % 2 == 0;
            int row = i / 2;
            body.addOrReplaceChild("arm_" + i, CubeListBuilder.create().texOffs(48, 0).mirror(!right).addBox(-1, 0, -1, 2, 20, 2),
                    PartPose.offset(right ? -4 : 4, -22 + row * 7, 0));
        }
        p.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 30).addBox(-1.5f, 0, -1.5f, 3, 24, 3), PartPose.offset(-1.8f, 0, 0));
        p.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(12, 30).addBox(-1.5f, 0, -1.5f, 3, 24, 3), PartPose.offset(1.8f, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }


    @Override
    public void setupAnim(VoidRenderState entity) {
        super.setupAnim(entity);
        float limbSwing = entity.walkAnimationPos, amount = entity.walkAnimationSpeed, age = entity.ageInTicks;
        float netHeadYaw = entity.yRot, headPitch = entity.xRot;
        float run = Mth.cos(limbSwing * 0.7f) * 1.1f * amount;
        rightLeg.xRot = run;
        leftLeg.xRot = -run;
        body.xRot = 0.25f * amount;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        for (int i = 0; i < 6; i++) {
            // The arms reach, each on its own beat.
            arms[i].xRot = -0.4f * amount + Mth.sin(age * 0.9f + i * 1.7f) * (0.25f + 0.6f * amount);
            arms[i].zRot = (i % 2 == 0 ? 1 : -1) * (0.15f + 0.1f * i);
        }
        // Signal loss: for a frame now and then, a part is somewhere slightly else.
        int frame = (int) (age * 3) + entity.id * 13;
        head.x = 1.5f + glitch(frame, 1) * 2f;
        body.z = glitch(frame, 2) * 1.5f;
        rightLeg.x = -1.8f + glitch(frame, 3);
    }

    private static float glitch(int frame, int salt) {
        int h = (frame * 73856093) ^ (salt * 19349663);
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h & 0xF) == 0 ? ((h >>> 8) & 1) * 2 - 1 : 0;
    }
}
