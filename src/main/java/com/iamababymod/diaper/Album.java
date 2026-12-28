package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Альбом воспоминаний: первое разное событие само становится снимком. Хранится у игрока, а не в предмете, поэтому не теряется. */
public final class Album {
    private static final String SHOTS = "mymod_album";

    /** Снимки по порядку страниц. Имя вида — это метка из Story. */
    public enum Kind {
        MET, READ, CRIB, PEN, STROLL, STROLL_WON, HIDE_FOUND, HIDE_WON, SWING, SLIDE, SAND, CAROUSEL, KITE, PUDDLE, SNOWMAN, SLED, FORT, PILLOW, DREAMLAND, DREAM_WHALE, DREAM_SEA, DREAM_MOON, DREAM_TOY, DOLLHOUSE, SISTERS, SECRET, DRAWING, BIRTHDAY, TEDDY_ALIVE, JUMPER_STAR, TIGHTS_RAN, TIGHTS, SAVED, KETER_MET, BOSS;

        public String flag() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        static Kind of(String flag) {
            return Arrays.stream(values()).filter(k -> k.flag().equals(flag)).findFirst().orElse(null);
        }
    }

    /** day = -1: было до альбома, снимок нарисован по памяти. style = -1: няни рядом не было. */
    public record Shot(int kind, int day, Component nanny, int style) {
        static final StreamCodec<RegistryFriendlyByteBuf, Shot> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Shot::kind, ByteBufCodecs.INT, Shot::day,
                ComponentSerialization.STREAM_CODEC, Shot::nanny, ByteBufCodecs.INT, Shot::style, Shot::new);

        public Kind what() {
            return Kind.values()[Math.clamp(kind, 0, Kind.values().length - 1)];
        }
    }

    private Album() {}

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Случилось что-то впервые: запомнить, а няня рядом пусть достаёт телефон. */
    public static void moment(Player who, String flag) {
        Kind kind = Kind.of(flag);
        if (kind == null || !(who instanceof ServerPlayer player)) {
            return;
        }
        NannyEntity nanny = player.level().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), n -> n.isAlive() && !n.isAngryAt(player)).stream()
                .min(java.util.Comparator.comparingDouble(n -> n.distanceToSqr(player) + (n.isKeter() ? 1000 : 0))).orElse(null);
        ListTag list = kept(player).getList(SHOTS, Tag.TAG_COMPOUND);
        CompoundTag shot = new CompoundTag();
        shot.putString("Kind", flag);
        shot.putInt("Day", (int) (player.level().getDayTime() / 24000) + 1);
        shot.putInt("Style", nanny == null ? -1 : nanny.getStyle().ordinal());
        shot.putString("Nanny", nanny == null ? "" : Component.Serializer.toJson(nanny.getDisplayName(), player.registryAccess()));
        list.add(shot);
        kept(player).put(SHOTS, list);
        if (list.size() >= 10) {
            Milestones.award(player, "album", "done");
        }
        if (nanny != null) {
            nanny.play().photograph(player);
        }
    }

    public static List<Shot> shots(ServerPlayer player) {
        List<Shot> out = new ArrayList<>();
        ListTag list = kept(player).getList(SHOTS, Tag.TAG_COMPOUND);
        for (Kind kind : Kind.values()) {
            CompoundTag found = null;
            for (int i = 0; i < list.size(); i++) {
                if (list.getCompound(i).getString("Kind").equals(kind.flag())) {
                    found = list.getCompound(i);
                }
            }
            if (found != null) {
                Component name = found.getString("Nanny").isEmpty() ? null : Component.Serializer.fromJson(found.getString("Nanny"), player.registryAccess());
                out.add(new Shot(kind.ordinal(), found.getInt("Day"), name == null ? Component.empty() : name, found.getInt("Style")));
            } else if (Story.has(player, kind.flag()) || kind == Kind.MET && Story.nannies(player) > 0) {
                out.add(new Shot(kind.ordinal(), -1, Component.empty(), -1));
            }
        }
        return out;
    }

    /** nanny — кто листает вместе с игроком, или -1. */
    public static void open(ServerPlayer player, int nanny) {
        PacketDistributor.sendToPlayer(player, new Open(nanny, shots(player), com.iamababymod.entity.Party.daysLeft(player)));
    }

    /** birthday — сколько дней до праздника, -1 — не празднуем. */
    public record Open(int nanny, List<Shot> shots, int birthday) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(MyMod.id("album"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Open::nanny,
                Shot.CODEC.apply(ByteBufCodecs.list()), Open::shots, ByteBufCodecs.INT, Open::birthday, Open::new);
        /** Подставляет MyModClient. */
        public static Consumer<Open> opener = p -> {};

        public void handle(IPayloadContext context) {
            opener.accept(this);
        }

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Клиент -> сервер: перевернул страницу (true) или закрыл альбом (false). */
    public record Turn(int nanny, boolean page) implements CustomPacketPayload {
        public static final Type<Turn> TYPE = new Type<>(MyMod.id("album_turn"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Turn> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, Turn::nanny, ByteBufCodecs.BOOL, Turn::page, Turn::new);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player && player.level().getEntity(nanny) instanceof NannyEntity who) {
                who.play().turned(player, page);
            }
        }

        @Override
        public Type<Turn> type() {
            return TYPE;
        }
    }
}
