package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.entity.Story;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Дневник дел: что уже пробовал и что ещё нет. Сами отметки — это метки и дни из Story. */
public final class Diary {
    /** Пять глав; за каждую заполненную — наклейка и звёздочка из сна. */
    public enum Chapter { GAMES, OUTSIDE, NURSERY, NANNY, DREAMS }

    /** Дело. Имя — метка из Story, picture — картинка из textures/gui/dream. rare — от игрока мало зависит, няня такого не советует. */
    public enum Deed {
        HIDE(Chapter.GAMES, "box"), PILLOW(Chapter.GAMES, "pillow"), FORT(Chapter.GAMES, "fort"), DRAWING(Chapter.GAMES, "drawing"), DOLLHOUSE(Chapter.GAMES, "dollhouse"),
        DOLLS_TOGETHER(Chapter.GAMES, "dollhouse"), JUMPER_STAR(Chapter.GAMES, "star"), STROLL_WON(Chapter.GAMES, "moon"), TIGHTS_RAN(Chapter.GAMES, "hedgehog"),
        DRAW_DIAPER(Chapter.GAMES, "drawing"),
        SWING(Chapter.OUTSIDE, "cloud"), SLIDE(Chapter.OUTSIDE, "rocket"), SAND(Chapter.OUTSIDE, "crab"), CAROUSEL(Chapter.OUTSIDE, "sheep"), KITE(Chapter.OUTSIDE, "kite"),
        PUDDLE(Chapter.OUTSIDE, "puddle"), SNOWMAN(Chapter.OUTSIDE, "snowman"), SLED(Chapter.OUTSIDE, "sled"), STROLL(Chapter.OUTSIDE, "tree"), WALK(Chapter.OUTSIDE, "squirrel"),
        PEN(Chapter.NURSERY, "ball"), JUMPER(Chapter.NURSERY, "balloon"), CHAIR(Chapter.NURSERY, "apple"), ROCKER(Chapter.NURSERY, "cloud"), CRIB(Chapter.NURSERY, "moon"),
        POWDER(Chapter.NURSERY, "bubble"), CREAM(Chapter.NURSERY, "drop"), SEMOLINA(Chapter.NURSERY, "cow"), MAT_DONE(Chapter.NURSERY, "bubble"), SWADDLE(Chapter.NURSERY, "balloon"),
        BREAKFAST(Chapter.NANNY, "apple"), READ(Chapter.NANNY, "owl"), SUNG(Chapter.NANNY, "note"), PATTED(Chapter.NANNY, "paw"), RATTLED(Chapter.NANNY, "ball"), SWADDLE_NANNY(Chapter.NANNY, "teddy"), CARRIED(Chapter.NANNY, "moon"),
        BIRTHDAY(Chapter.NANNY, "cake", true), SISTERS(Chapter.NANNY, "bracelet", true), KETER_MET(Chapter.NANNY, "star", true),
        DREAMLAND(Chapter.DREAMS, "cloud", true), DREAM_WHALE(Chapter.DREAMS, "whale", true), DREAM_SEA(Chapter.DREAMS, "fish", true), DREAM_MOON(Chapter.DREAMS, "planet", true),
        DREAM_TOY(Chapter.DREAMS, "owl", true), DREAM_DECOR(Chapter.DREAMS, "dollhouse", true), DREAM_DIAPER(Chapter.DREAMS, "cloud", true), TEDDY_ALIVE(Chapter.DREAMS, "teddy", true);

        public final Chapter chapter;
        public final String picture;
        public final boolean rare;

        Deed(Chapter chapter, String picture) {
            this(chapter, picture, false);
        }

        Deed(Chapter chapter, String picture, boolean rare) {
            this.chapter = chapter;
            this.picture = picture;
            this.rare = rare;
        }

        public String flag() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("diary.iamababymod." + flag());
        }

        @Nullable
        public static Deed of(String flag) {
            return Arrays.stream(values()).filter(d -> d.flag().equals(flag)).findFirst().orElse(null);
        }

        public static List<Deed> in(Chapter chapter) {
            return Arrays.stream(values()).filter(d -> d.chapter == chapter).toList();
        }
    }

    /** Ещё не пробовал; было, но до дневника. */
    public static final int NEVER = -1, LONG_AGO = -2;

    private Diary() {}

    static int when(Player player, Deed deed) {
        long ago = Story.daysAgo(player, deed.flag());
        return ago >= 0 ? (int) Math.min(ago, 9999) : Story.has(player, deed.flag()) ? LONG_AGO : NEVER;
    }

    /** Чем заняться: сначала то, чего ещё не было. */
    public static Deed idea(ServerPlayer player) {
        List<Deed> all = Arrays.stream(Deed.values()).filter(d -> !d.rare && fits(player, d)).toList();
        List<Deed> fresh = all.stream().filter(d -> when(player, d) == NEVER).toList();
        List<Deed> from = fresh.isEmpty() ? all : fresh;
        return from.get(player.getRandom().nextInt(from.size()));
    }

    /** Подходит ли сейчас погода и время. */
    private static boolean fits(ServerPlayer player, Deed deed) {
        long hour = player.level().getDayTime() % 24000;
        return switch (deed) {
            case SNOWMAN, SLED -> ColdLogic.snowy(player);
            case PUDDLE -> player.level().isRaining();
            case BREAKFAST -> hour < 2500;
            case READ, SUNG, CRIB -> hour > 11500;
            case WALK -> hour < 10000;
            case PATTED, TIGHTS_RAN -> false; // само случится
            default -> true;
        };
    }

    public static boolean complete(Player player, Chapter chapter) {
        return Deed.in(chapter).stream().allMatch(d -> when(player, d) != NEVER);
    }

    public static void open(ServerPlayer player) {
        List<Integer> days = new ArrayList<>();
        for (Deed deed : Deed.values()) {
            days.add(when(player, deed));
        }
        if (days.stream().filter(d -> d != NEVER).count() >= 10) {
            Milestones.award(player, "diary", "done");
        }
        int stickers = 0;
        for (Chapter chapter : Chapter.values()) {
            if (complete(player, chapter)) {
                stickers |= 1 << chapter.ordinal();
                String flag = "diary:" + chapter.name().toLowerCase(Locale.ROOT);
                if (!Story.has(player, flag)) {
                    Story.set(player, flag);
                    DiaperLogic.give(player, new ItemStack(MyMod.DREAM_STAR.get()));
                    DiaperLogic.say(player, Component.translatable("message.iamababymod.sticker"));
                    DiaperLogic.play(player, net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 0.5F, 1.6F);
                }
            }
        }
        if (stickers == (1 << Chapter.values().length) - 1) {
            Milestones.award(player, "diary_full", "done");
        }
        Notebook.opened(player);
        PacketDistributor.sendToPlayer(player, new Open(Mood.of(player).ordinal(), (int) Mood.fun(player), Mood.rest(player), stickers, days, Notebook.book(player)));
    }

    public record Open(int mood, int fun, int rest, int stickers, List<Integer> days, net.minecraft.nbt.CompoundTag book) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(MyMod.id("diary"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::mood, ByteBufCodecs.VAR_INT, Open::fun,
                ByteBufCodecs.VAR_INT, Open::rest, ByteBufCodecs.VAR_INT, Open::stickers, ByteBufCodecs.INT.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list(100)), Open::days,
                ByteBufCodecs.TRUSTED_COMPOUND_TAG.cast(), Open::book, Open::new);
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
}
