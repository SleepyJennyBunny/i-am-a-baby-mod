package com.iamababymod.entity;

import com.iamababymod.MyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клиент -> сервер: нажатая кнопка или своё сообщение няне. */
public record NannyAnswerPayload(int entityId, String action, int number, String text) implements CustomPacketPayload {
    public static final int MAX_TEXT = 120;
    public static final Type<NannyAnswerPayload> TYPE = new Type<>(MyMod.id("nanny_answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NannyAnswerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NannyAnswerPayload::entityId,
            ByteBufCodecs.stringUtf8(16), NannyAnswerPayload::action,
            ByteBufCodecs.VAR_INT, NannyAnswerPayload::number,
            ByteBufCodecs.stringUtf8(MAX_TEXT), NannyAnswerPayload::text, NannyAnswerPayload::new);

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.level().getEntity(entityId) instanceof NannyEntity nanny
                && nanny.isAlive() && nanny.distanceToSqr(player) <= 100) {
            if (action.equals("text")) {
                nanny.onText(player, text);
            } else {
                nanny.onButton(player, action, number);
            }
        }
    }

    @Override
    public Type<NannyAnswerPayload> type() {
        return TYPE;
    }
}
