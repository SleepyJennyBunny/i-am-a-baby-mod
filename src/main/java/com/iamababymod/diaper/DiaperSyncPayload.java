package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер -> клиент: что надето на игроке с данным id. */
public record DiaperSyncPayload(int entityId, boolean worn, int color, boolean used, boolean pacifier, int pacifierColor, int hero, int pacifierHero,
        ItemStack tights, int tightsLock, String art, int fill, int swaddle, boolean bow, int wriggles)
        implements CustomPacketPayload {
    public static final Type<DiaperSyncPayload> TYPE = new Type<>(MyMod.id("diaper_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DiaperSyncPayload> STREAM_CODEC = StreamCodec.ofMember(DiaperSyncPayload::write, DiaperSyncPayload::read);

    public static DiaperSyncPayload of(Player player) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        return new DiaperSyncPayload(player.getId(), d.worn, d.color, d.used, d.pacifier, d.pacifierColor, id(d.hero), id(d.pacifierHero), d.tights.copy(), d.tightsLock, d.art, d.fill, d.swaddle, d.swaddleBow, d.wriggles);
    }

    /** 0 — без персонажа. */
    private static int id(@Nullable Pattern hero) {
        return hero == null ? 0 : hero.ordinal();
    }

    @Nullable
    private static Pattern hero(int id) {
        Pattern p = Pattern.BY_ID.apply(id);
        return p.isHero() ? p : null;
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(worn);
        buf.writeInt(color);
        buf.writeBoolean(used);
        buf.writeBoolean(pacifier);
        buf.writeInt(pacifierColor);
        buf.writeVarInt(hero);
        buf.writeVarInt(pacifierHero);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, tights);
        buf.writeVarInt(tightsLock);
        buf.writeUtf(art);
        buf.writeVarInt(fill);
        buf.writeVarInt(swaddle);
        buf.writeBoolean(bow);
        buf.writeVarInt(wriggles);
    }

    private static DiaperSyncPayload read(RegistryFriendlyByteBuf buf) {
        return new DiaperSyncPayload(buf.readVarInt(), buf.readBoolean(), buf.readInt(), buf.readBoolean(), buf.readBoolean(), buf.readInt(),
                buf.readVarInt(), buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt());
    }

    public void handle(IPayloadContext context) {
        if (context.player().level().getEntity(entityId) instanceof Player player) {
            DiaperData d = player.getData(MyMod.DIAPER_DATA);
            d.worn = worn;
            d.color = color;
            d.used = used;
            d.pacifier = pacifier;
            d.pacifierColor = pacifierColor;
            d.hero = hero(hero);
            d.pacifierHero = hero(pacifierHero);
            d.tights = tights;
            d.tightsLock = tightsLock;
            d.art = art;
            d.fill = fill;
            d.swaddleBow = bow;
            if (wriggles > d.wriggles) {
                d.wriggleAt = player.tickCount;
            }
            d.wriggles = wriggles;
            if (d.swaddle != swaddle) {
                d.swaddle = swaddle;
                d.swaddleAt = player.tickCount;
            }
        }
    }

    @Override
    public Type<DiaperSyncPayload> type() {
        return TYPE;
    }
}
