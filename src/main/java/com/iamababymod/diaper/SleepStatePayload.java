package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер -> игрок и все, кто его видит: уснул или ворочается, сколько уюта рядом (и ещё 8, если рядом мишка, 16, если няня поёт, 32, если открыта Страна снов), что снится (0 — ничего) и на какую тему. */
public record SleepStatePayload(int entityId, boolean asleep, int cozy, boolean nanny, int dream, int theme) implements CustomPacketPayload {
    public static final Type<SleepStatePayload> TYPE = new Type<>(MyMod.id("sleep_state"));
    public static final StreamCodec<ByteBuf, SleepStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SleepStatePayload::entityId, ByteBufCodecs.BOOL, SleepStatePayload::asleep, ByteBufCodecs.VAR_INT, SleepStatePayload::cozy,
            ByteBufCodecs.BOOL, SleepStatePayload::nanny, ByteBufCodecs.VAR_INT, SleepStatePayload::dream, ByteBufCodecs.VAR_INT, SleepStatePayload::theme,
            SleepStatePayload::new);

    public void handle(IPayloadContext context) {
        if (context.player().level().getEntity(entityId) instanceof Player player) {
            DiaperData d = player.getData(MyMod.DIAPER_DATA);
            d.asleep = asleep;
            d.cozy = cozy & 7;
            d.teddyNear = (cozy & 8) != 0;
            d.lullaby = (cozy & 16) != 0;
            d.dreamsOpen = (cozy & 32) != 0;
            d.nannyNear = nanny;
            d.dream = dream;
            d.theme = theme;
        }
    }

    @Override
    public Type<SleepStatePayload> type() {
        return TYPE;
    }
}
