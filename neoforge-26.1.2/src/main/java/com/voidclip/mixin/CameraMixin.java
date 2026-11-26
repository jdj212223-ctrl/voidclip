package com.voidclip.mixin;

import com.voidclip.client.NoclipClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the noclip sequence put your eyes on the floor, and then slowly lift them. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    public abstract Vec3 position();

    // 26.1: the camera follows its entity in alignWithEntity, before the frustum is built from its position.
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void voidclip$noclipOffset(float partial, CallbackInfo ci) {
        double off = NoclipClient.cameraYOffset(partial);
        if (off != 0) {
            Vec3 p = position();
            setPosition(p.x, p.y + off, p.z);
        }
    }
}
