package com.iamababymod.entity;

import com.iamababymod.MyMod;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер -> клиент: что сказала няня и что ей можно ответить. Без вариантов ответа окно закрывается. */
public record NannyDialogPayload(int entityId, boolean fromNanny, int hearts, List<Component> lines, List<Option> options,
        List<Integer> traits) implements CustomPacketPayload {
    public record Option(Component label, String action, int number) {
        static final StreamCodec<RegistryFriendlyByteBuf, Option> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Option::label,
                ByteBufCodecs.STRING_UTF8, Option::action,
                ByteBufCodecs.VAR_INT, Option::number, Option::new);
    }

    public static final Type<NannyDialogPayload> TYPE = new Type<>(MyMod.id("nanny_dialog"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NannyDialogPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NannyDialogPayload::entityId,
            ByteBufCodecs.BOOL, NannyDialogPayload::fromNanny,
            ByteBufCodecs.VAR_INT, NannyDialogPayload::hearts,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), NannyDialogPayload::lines,
            Option.STREAM_CODEC.apply(ByteBufCodecs.list()), NannyDialogPayload::options,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), NannyDialogPayload::traits, NannyDialogPayload::new);

    /** Подставляет MyModClient. */
    public static Consumer<NannyDialogPayload> opener = p -> {};

    public void handle(IPayloadContext context) {
        opener.accept(this);
    }

    @Override
    public Type<NannyDialogPayload> type() {
        return TYPE;
    }
}
