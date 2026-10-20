package com.voidclip.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.voidclip.VoidClip;
import com.voidclip.VoidConfig;
import com.voidclip.client.ClientState;
import com.voidclip.client.GrabClient;
import com.voidclip.client.NoclipClient;
import com.voidclip.client.fx.TraumaFx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class Overlays {
    private static final ResourceLocation VIGNETTE = VoidClip.id("textures/gui/vignette.png");

    private Overlays() {}

    /** Stack 1: the edges darken. Inside: they darken more the longer you stay. Stack 5+: the lights stutter. */
    public static void trauma(GuiGraphics g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        float a = 0;
        if (ClientState.stacks > 0) a += 0.25f + 0.07f * (ClientState.stacks - 1);
        if (ClientState.inBackrooms()) a += 0.15f + 0.25f * Math.min(1f, ClientState.visitTicks / 24000f);
        a = Mth.clamp(a, 0f, 0.92f);
        if (a > 0) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.setColor(1f, 1f, 1f, a);
            g.blit(VIGNETTE, 0, 0, 0, 0, w, h, w, h);
            g.setColor(1f, 1f, 1f, 1f);
            RenderSystem.disableBlend();
        }
        if (TraumaFx.flicker > 0 && TraumaFx.flicker % 2 == 0) g.fill(0, 0, w, h, 0xC0000000);
    }

    /** The grab. Black, white, black, white. The audio does the rest. */
    public static void grab(GuiGraphics g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (GrabClient.taken > 0) {
            g.fill(0, 0, w, h, 0xFF000000);
            return;
        }
        if (GrabClient.escaped > 0) {
            g.fill(0, 0, w, h, ((GrabClient.escaped * 10) << 24));
        }
        if (!GrabClient.active) return;
        int t = GrabClient.ticks;
        if (VoidConfig.CLIENT.reduceFlashing.get()) {
            int alpha = (int) (110 + 70 * Math.sin(t * 0.25));
            g.fill(0, 0, w, h, (alpha << 24) | 0x200000);
        } else {
            g.fill(0, 0, w, h, (t / 3) % 2 == 0 ? 0xF2000000 : 0xF2FFFFFF);
        }

        Minecraft mc = Minecraft.getInstance();
        int bw = 140, bh = 6;
        int x = w / 2 - bw / 2, y = h / 2 + 34;
        g.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, 0xFF7A0000);
        g.fill(x, y, x + bw, y + bh, 0xFF000000);
        g.fill(x, y, x + (int) (bw * GrabClient.progress), y + bh, 0xFFEDEDED);
        Component label = Component.translatable("voidclip.struggle", mc.options.keyJump.getTranslatedKeyMessage());
        g.drawCenteredString(mc.font, label, w / 2, y - 12, 0xFFFF3030);
    }

    /** Noclip darkness and blackouts. Drawn over everything. */
    public static void black(GuiGraphics g, DeltaTracker delta) {
        float a = NoclipClient.blackAlpha(delta.getGameTimeDeltaPartialTick(false));
        if (a <= 0) return;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int) (a * 255) << 24));
    }
}
