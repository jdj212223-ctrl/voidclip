package com.voidclip.network;

import com.voidclip.VoidClip;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cut to black for a while. */
public record BlackoutPayload(int ticks) implements CustomPacketPayload {
    public static final Type<BlackoutPayload> TYPE = new Type<>(VoidClip.id("blackout"));
    public static final StreamCodec<ByteBuf, BlackoutPayload> CODEC = ByteBufCodecs.VAR_INT.map(BlackoutPayload::new, BlackoutPayload::ticks);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
