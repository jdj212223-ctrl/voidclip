package com.voidclip.network;

import com.voidclip.VoidClip;
import com.voidclip.client.ClientPayloads;
import com.voidclip.entity.GrabManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VoidClip.MODID)
public final class ModNetwork {
    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        // Client handlers live in nested lambdas so the client class is only linked on the client.
        r.playToClient(SyncTraumaPayload.TYPE, SyncTraumaPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientPayloads.sync(p)));
        r.playToClient(NoclipPayload.TYPE, NoclipPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientPayloads.noclip(p)));
        r.playToClient(GrabPayload.TYPE, GrabPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientPayloads.grab(p)));
        r.playToClient(BlackoutPayload.TYPE, BlackoutPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientPayloads.blackout(p)));
        r.playToServer(StrugglePayload.TYPE, StrugglePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) GrabManager.struggle(sp);
        }));
    }
}
