package com.voidclip.network;

import com.voidclip.VoidClip;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Someone (maybe you) has started slipping out of the world. */
public record NoclipPayload(int entityId) implements CustomPacketPayload {
    public static final Type<NoclipPayload> TYPE = new Type<>(VoidClip.id("noclip"));
    public static final StreamCodec<ByteBuf, NoclipPayload> CODEC = ByteBufCodecs.VAR_INT.map(NoclipPayload::new, NoclipPayload::entityId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
