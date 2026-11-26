package com.voidclip.client.render;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** What VoidClip's renderers and models need to know about an entity this frame (26.1 renders from a snapshot). */
public class VoidRenderState extends HumanoidRenderState {
    public int id;
    public int tick;
    public boolean frozen;
    public boolean ghost;
    public float extra;
}
