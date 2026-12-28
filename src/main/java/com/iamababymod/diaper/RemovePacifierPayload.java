package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клиент -> сервер: Shift + ПКМ пустой рукой в воздух. */
public record RemovePacifierPayload() implements CustomPacketPayload {
    public static final Type<RemovePacifierPayload> TYPE = new Type<>(MyMod.id("remove_pacifier"));
    public static final StreamCodec<ByteBuf, RemovePacifierPayload> STREAM_CODEC = StreamCodec.unit(new RemovePacifierPayload());

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacifierLogic.canTakeOut(player)) {
            PacifierLogic.takeOut(player);
        }
    }

    @Override
    public Type<RemovePacifierPayload> type() {
        return TYPE;
    }
}
