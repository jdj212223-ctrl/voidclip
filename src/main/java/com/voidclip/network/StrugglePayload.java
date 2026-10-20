package com.voidclip.network;

import com.voidclip.VoidClip;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One press of jump while held. */
public record StrugglePayload() implements CustomPacketPayload {
    public static final StrugglePayload INSTANCE = new StrugglePayload();
    public static final Type<StrugglePayload> TYPE = new Type<>(VoidClip.id("struggle"));
    public static final StreamCodec<ByteBuf, StrugglePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
