package com.voidclip.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.VoidClip;
import com.voidclip.client.model.GauntModel;
import com.voidclip.entity.Apparition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A silhouette in a dark corner. */
public class ApparitionRenderer extends EntityRenderer<Apparition, VoidRenderState> {
    private static final Identifier TEXTURE = VoidClip.id("textures/entity/apparition.png");
    private static final float[] SCALES = {1.05f, 0.85f, 1.45f, 0.95f};
    private final GauntModel model;

    public ApparitionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new GauntModel(ctx.bakeLayer(GauntModel.LAYER));
        this.shadowRadius = 0;
    }

    @Override
    public VoidRenderState createRenderState() {
        return new VoidRenderState();
    }

    @Override
    public void extractRenderState(Apparition e, VoidRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        float age = e.tickCount + partial;
        s.extra = Mth.clamp(Math.min(age / 6f, (e.lifetime - age) / 6f), 0f, 1f);
        s.id = e.variant;
        s.bodyRot = e.getYRot();
        s.tick = e.tickCount;
    }

    @Override
    public void submit(VoidRenderState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        int alpha = (int) (s.extra * 220);
        if (alpha > 2) {
            float sc = SCALES[Math.floorMod(s.id, SCALES.length)];
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180f - s.bodyRot));
            pose.scale(-sc, -sc, sc);
            pose.translate(0, -1.501, 0);
            s.walkAnimationPos = 0;
            s.walkAnimationSpeed = 0;
            s.yRot = 0;
            s.xRot = 0;
            out.submitModel(model, s, pose, RenderTypes.entityTranslucent(TEXTURE), s.lightCoords, OverlayTexture.NO_OVERLAY,
                    (alpha << 24) | 0xFFFFFF, null, 0, null);
            pose.popPose();
        }
        super.submit(s, pose, out, camera);
    }
}
