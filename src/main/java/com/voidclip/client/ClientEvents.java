package com.voidclip.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voidclip.VoidClip;
import com.voidclip.client.fx.TraumaFx;
import com.voidclip.client.gui.WrongDeathScreen;
import com.voidclip.client.sound.ClientSounds;
import com.voidclip.client.sound.EchoEngine;
import com.voidclip.network.StrugglePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = VoidClip.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean reentrantRender;

    private ClientEvents() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        // Paused means paused: no echoes, flicker or flashbacks behind the menu.
        if (mc.player == null || mc.isPaused()) return;
        ClientState.update();
        NoclipClient.tick();
        GrabClient.tick();
        ClientSounds.tick();
        TraumaFx.tick();
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.reset();
        NoclipClient.reset();
        GrabClient.reset();
        ClientSounds.reset();
        TraumaFx.reset();
    }

    // ------------------------------------------------------------------ sound

    @SubscribeEvent
    public static void playSound(PlaySoundEvent e) {
        ClientSounds.onPlay(e);
    }

    @SubscribeEvent
    public static void sourceStart(PlaySoundSourceEvent e) {
        EchoEngine.onSource(e.getChannel(), e.getSound());
    }

    @SubscribeEvent
    public static void streamStart(PlayStreamingSourceEvent e) {
        EchoEngine.onSource(e.getChannel(), e.getSound());
    }

    @SubscribeEvent
    public static void screenOpen(ScreenEvent.Opening e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getNewScreen() instanceof DeathScreen && ClientState.bled && mc.level != null && !mc.level.getLevelData().isHardcore()) {
            e.setNewScreen(new WrongDeathScreen());
            return;
        }
        if (e.getNewScreen() instanceof AbstractContainerScreen<?> && e.getCurrentScreen() == null) ClientSounds.rustle(1f);
    }

    @SubscribeEvent
    public static void screenClose(ScreenEvent.Closing e) {
        if (e.getScreen() instanceof AbstractContainerScreen<?>) ClientSounds.rustle(0.85f);
    }

    // ------------------------------------------------------------------ input

    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent e) {
        if (!NoclipClient.active() && !GrabClient.active) return;
        Input in = e.getInput();
        in.forwardImpulse = 0;
        in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        Minecraft mc = Minecraft.getInstance();
        if (!GrabClient.active || mc.screen != null || e.getAction() != GLFW.GLFW_PRESS) return;
        if (mc.options.keyJump.matches(e.getKey(), e.getScanCode())) PacketDistributor.sendToServer(StrugglePayload.INSTANCE);
    }

    // ------------------------------------------------------------------ camera, fog

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles e) {
        float pt = (float) e.getPartialTick();
        float t = ClientState.clientTicks + pt;
        float[] n = NoclipClient.cameraAngles(pt);
        if (n != null) {
            e.setYaw(e.getYaw() + n[0]);
            e.setPitch(Mth.clamp(e.getPitch() + n[1], -90, 90));
            e.setRoll(e.getRoll() + n[2]);
        }
        if (ClientState.stacks >= 4) {
            // Hands shake. So does everything you look at.
            float k = 0.25f * (ClientState.stacks - 3);
            e.setYaw(e.getYaw() + Mth.sin(t * 1.7f) * k * Mth.sin(t * 0.13f));
            e.setPitch(e.getPitch() + Mth.cos(t * 2.3f) * k * 0.8f * Mth.sin(t * 0.11f));
        }
        if (ClientState.inBackrooms()) {
            float drift = Math.min(1.5f, ClientState.visitTicks / 24000f * 1.5f);
            e.setRoll(e.getRoll() + Mth.sin(t * 0.021f) * drift);
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (!ClientState.inBackrooms()) return;
        float t = ClientState.clientTicks + (float) e.getPartialTick();
        double wrong = 0.05 * Math.min(1.0, ClientState.visitTicks / 12000.0);
        e.setFOV(e.getFOV() * (1 + wrong * Math.sin(t * 0.017)));
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog e) {
        if (!ClientState.inBackrooms() || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float far = ClientState.level.fogFar();
        e.setFarPlaneDistance(Math.min(e.getFarPlaneDistance(), far));
        e.setNearPlaneDistance(far * 0.05f);
        e.setFogShape(FogShape.SPHERE);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (!ClientState.inBackrooms()) return;
        int c = ClientState.level.fogColor();
        e.setRed(((c >> 16) & 0xFF) / 255f);
        e.setGreen(((c >> 8) & 0xFF) / 255f);
        e.setBlue((c & 0xFF) / 255f);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (ClientState.stacks < 4) return;
        float t = ClientState.clientTicks + e.getPartialTick();
        float k = 0.006f * (ClientState.stacks - 3);
        e.getPoseStack().translate(Mth.sin(t * 1.3f) * k, Mth.cos(t * 1.9f) * k, 0);
    }

    // ------------------------------------------------------------------ the noclip, from outside

    // Last, so a mod that cancels the render (bat forms, invisibility) cancels before we push:
    // a cancelled Pre never gets its Post, and an unpopped pose crashes the frame.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderPlayerPre(RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        float spin = NoclipClient.bodySpin(p.getId(), e.getPartialTick());
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        if (Float.isNaN(spin)) return;
        float sink = NoclipClient.bodySink(p.getId(), e.getPartialTick());
        float jitter = (float) Math.sin((ClientState.clientTicks + e.getPartialTick()) * 7.3) * 0.08f;
        // The legs go first.
        pose.translate(jitter, -sink, -jitter);
        pose.mulPose(Axis.YP.rotationDegrees(reentrantRender ? -spin : spin));
        if (!reentrantRender) pose.mulPose(Axis.XP.rotationDegrees(spin * 0.05f));
    }

    @SubscribeEvent
    public static void renderPlayerPost(RenderPlayerEvent.Post e) {
        e.getPoseStack().popPose();
        Player p = e.getEntity();
        if (reentrantRender || Float.isNaN(NoclipClient.bodySpin(p.getId(), e.getPartialTick()))) return;
        // ...and at the same time, the other way.
        reentrantRender = true;
        try {
            float yaw = Mth.lerp(e.getPartialTick(), p.yRotO, p.getYRot());
            e.getRenderer().render((AbstractClientPlayer) p, yaw, e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
        } finally {
            reentrantRender = false;
        }
    }
}
