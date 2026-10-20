package com.voidclip.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** No sky. No clouds. No sun. A ceiling. */
public class BackroomsEffects extends DimensionSpecialEffects {
    public BackroomsEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }
}
