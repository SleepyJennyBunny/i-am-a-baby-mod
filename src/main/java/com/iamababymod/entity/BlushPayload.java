package com.iamababymod.entity;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер -> игрок: щёки горят (true) или уже отпустило. */
public record BlushPayload(boolean on) implements CustomPacketPayload {
    public static final Type<BlushPayload> TYPE = new Type<>(MyMod.id("blush"));
    public static final StreamCodec<ByteBuf, BlushPayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(BlushPayload::new, BlushPayload::on);
    /** Смущён ли игрок этого клиента. */
    public static boolean blushing;

    public void handle(IPayloadContext context) {
        blushing = on;
    }

    @Override
    public Type<BlushPayload> type() {
        return TYPE;
    }
}
