package com.voidclip.network;

import com.voidclip.VoidClip;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Grab state. outcome: 0 ongoing, 1 escaped, 2 taken. */
public record GrabPayload(int grabberId, float progress, int ticksLeft, int outcome) implements CustomPacketPayload {
    public static final int ONGOING = 0, ESCAPED = 1, TAKEN = 2;
    public static final Type<GrabPayload> TYPE = new Type<>(VoidClip.id("grab"));
    public static final StreamCodec<ByteBuf, GrabPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GrabPayload::grabberId,
            ByteBufCodecs.FLOAT, GrabPayload::progress,
            ByteBufCodecs.VAR_INT, GrabPayload::ticksLeft,
            ByteBufCodecs.VAR_INT, GrabPayload::outcome,
            GrabPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
