package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DreamBuilder.Theme;
import com.iamababymod.entity.Story;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сонная коллекция: игрушки, которые бывают только в сундучках Страны снов. Хранится у игрока, стоят они в кукольном домике. */
public enum DreamToy {
    SHEEP(Theme.CLOUDS, false, false), CLOUD(Theme.CLOUDS, true, true), RAINBOW(Theme.CLOUDS, true, false),
    OWL(Theme.STARS, false, false), MOON(Theme.STARS, true, true), GARLAND(Theme.STARS, true, true),
    MUSHROOM(Theme.FOREST, false, true), STRAWBERRY(Theme.FOREST, false, false), HEDGEHOG(Theme.FOREST, false, false),
    SHELL(Theme.SEA, false, false), BOAT(Theme.SEA, false, false), FISH(Theme.SEA, true, false),
    ROCKET(Theme.SPACE, false, false), CHEESE(Theme.SPACE, false, false), PLANET(Theme.SPACE, true, false);

    public static final int ALL = (1 << values().length) - 1;
    private static final String KEPT = "mymod_dream_toys";
    private static final int CHANCE = 30;
    /** Только клиент: что нашёл сам игрок. */
    public static int mine;

    public final Theme theme;
    /** Висит на стене или под потолком; светится в темноте. */
    public final boolean hangs, glows;

    DreamToy(Theme theme, boolean hangs, boolean glows) {
        this.theme = theme;
        this.hangs = hangs;
        this.glows = glows;
    }

    public Component title() {
        return Component.translatable("toy.iamababymod." + name().toLowerCase(Locale.ROOT));
    }

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int mask(Player player) {
        return kept(player).getInt(KEPT) & ALL;
    }

    public boolean in(int mask) {
        return (mask >> ordinal() & 1) != 0;
    }

    /** Нет ли в сундучке новой игрушки. sure — в этом сне ещё ни одной не было, а сундучок последний. */
    public static boolean find(ServerPlayer player, Theme theme, boolean sure, RandomSource random) {
        int mask = mask(player);
        List<DreamToy> can = Arrays.stream(values()).filter(t -> t.theme == theme && !t.in(mask)).toList();
        if (can.isEmpty() || !sure && random.nextInt(100) >= CHANCE) {
            return false;
        }
        can.get(random.nextInt(can.size())).give(player);
        return true;
    }

    public void give(ServerPlayer player) {
        int mask = mask(player) | 1 << ordinal();
        kept(player).putInt(KEPT, mask);
        PacketDistributor.sendToPlayer(player, new Sync(mask, ordinal()));
        DiaperLogic.say(player, Component.translatable("message.iamababymod.dream_toy", title(), Integer.bitCount(mask), values().length));
        DiaperLogic.play(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4F);
        Story.set(player, "dream_toy");
        if (mask == ALL) {
            Milestones.award(player, "dream_toys", "done");
            DiaperLogic.give(player, new ItemStack(MyMod.DREAM_STAR.get(), 3));
            DiaperLogic.say(player, Phrases.random("dream_toys_all", player.getRandom()));
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Sync(mask(player), -1));
    }

    /** Подписка на вход в игру: у enum её отдельным классом. */
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                sync(player);
            }
        }
    }

    /** Сервер -> клиент: что собрано и что нашлось только что (или -1). */
    public record Sync(int mask, int fresh) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(MyMod.id("dream_toys"));
        public static final StreamCodec<ByteBuf, Sync> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sync::mask, ByteBufCodecs.INT, Sync::fresh, Sync::new);
        /** Показать находку; подставляет MyModClient. */
        public static Consumer<DreamToy> found = toy -> {};

        public void handle(IPayloadContext context) {
            mine = mask;
            if (fresh >= 0 && fresh < DreamToy.values().length) {
                found.accept(DreamToy.values()[fresh]);
            }
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }
}
