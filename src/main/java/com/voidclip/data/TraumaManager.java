package com.voidclip.data;

import com.voidclip.advancement.VoidTrigger;
import com.voidclip.network.SyncTraumaPayload;
import com.voidclip.registry.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TraumaManager {
    private TraumaManager() {}

    public static TraumaData get(ServerPlayer player) {
        return player.getData(ModAttachments.TRAUMA);
    }

    public static void add(ServerPlayer player, int amount) {
        TraumaData d = get(player);
        d.stacks = Math.min(TraumaData.MAX_STACKS, d.stacks + amount);
        changed(player);
    }

    /** Raise to at least {@code floor}, then one more. Dying inside costs everything. */
    public static void atLeast(ServerPlayer player, int floor) {
        TraumaData d = get(player);
        d.stacks = Math.min(TraumaData.MAX_STACKS, Math.max(d.stacks + 1, floor));
        changed(player);
    }

    public static void set(ServerPlayer player, int stacks) {
        get(player).stacks = Math.max(0, Math.min(TraumaData.MAX_STACKS, stacks));
        changed(player);
    }

    public static void changed(ServerPlayer player) {
        TraumaData d = get(player);
        if (d.stacks >= 3) VoidTrigger.fire(player, VoidTrigger.CORNERS);
        if (d.stacks >= 5) VoidTrigger.fire(player, VoidTrigger.STILL_HEAR);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        TraumaData d = get(player);
        PacketDistributor.sendToPlayer(player, new SyncTraumaPayload(d.stacks, d.bled, d.depth, d.backroomsTicks));
    }
}
