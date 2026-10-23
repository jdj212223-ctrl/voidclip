package com.voidclip.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends only to real connections that negotiated our channels: fake players and test players have none. */
public final class Net {
    private Net() {}

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        // Other mods' FakePlayers have a connection with no network channel behind it; even asking it throws.
        if (player instanceof FakePlayer || player.connection == null) return;
        if (player.connection.hasChannel(payload)) PacketDistributor.sendToPlayer(player, payload);
    }
}
