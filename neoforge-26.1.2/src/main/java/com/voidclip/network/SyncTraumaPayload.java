package com.voidclip.network;

import com.voidclip.VoidClip;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncTraumaPayload(int stacks, boolean bled, int depth, long backroomsTicks) implements CustomPacketPayload {
    public static final Type<SyncTraumaPayload> TYPE = new Type<>(VoidClip.id("sync_trauma"));
    public static final StreamCodec<ByteBuf, SyncTraumaPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncTraumaPayload::stacks,
            ByteBufCodecs.BOOL, SyncTraumaPayload::bled,
            ByteBufCodecs.VAR_INT, SyncTraumaPayload::depth,
            ByteBufCodecs.VAR_LONG, SyncTraumaPayload::backroomsTicks,
            SyncTraumaPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
