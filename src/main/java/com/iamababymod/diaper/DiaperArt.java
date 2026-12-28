package com.iamababymod.diaper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.iamababymod.MyMod;
import com.iamababymod.item.DiaperItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Особый рисунок подгузника: свой, мелками (клеточки из Drawing), или редкий из Страны снов. Пустая строка — обычный. */
public final class DiaperArt {
    public static final String NONE = "", CLOUD = "cloud", RAINBOW = "rainbow";
    /** Раз во сколько сундучков попадается редкий. */
    private static final int LUCK = 8;
    public static final Codec<String> CODEC = Codec.STRING.validate(s -> valid(s) ? DataResult.success(s) : DataResult.error(() -> "Это не рисунок"));

    private DiaperArt() {}

    public static boolean valid(String art) {
        return art.isEmpty() || rare(art) || Drawing.valid(art);
    }

    public static boolean rare(String art) {
        return art.equals(CLOUD) || art.equals(RAINBOW);
    }

    public static boolean drawn(String art) {
        return art.length() > RAINBOW.length();
    }

    /** Часть ключа перевода: crayon, cloud или rainbow. */
    public static String kind(String art) {
        return drawn(art) ? "crayon" : art;
    }

    public static String of(ItemStack stack) {
        return stack.getOrDefault(MyMod.ART, NONE);
    }

    /** Рисунок заменяет персонажа, а цвет остаётся. */
    public static ItemStack put(ItemStack stack, String art) {
        if (!art.isEmpty()) {
            stack.set(MyMod.ART, art);
            stack.remove(MyMod.DESIGN);
        }
        return stack;
    }

    /** Значение для модели предмета. */
    public static float modelValue(ItemStack stack) {
        String art = of(stack);
        return art.isEmpty() ? 0 : drawn(art) ? 0.25F : art.equals(CLOUD) ? 0.5F : 1;
    }

    /** Мелки в одной руке, подгузник в другой. */
    public static boolean draw(ServerPlayer player, String cells) {
        if (!Drawing.valid(cells) || cells.equals(Drawing.BLANK)) {
            return false;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack diaper = player.getItemInHand(hand);
            ItemStack crayons = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (diaper.getItem() instanceof DiaperItem && crayons.is(MyMod.CRAYONS)) {
                ItemStack out = put(diaper.copyWithCount(1), cells);
                diaper.consume(1, player);
                if (!player.hasInfiniteMaterials()) {
                    crayons.hurtAndBreak(1, player.serverLevel(), player, item -> DiaperLogic.play(player, SoundEvents.ITEM_BREAK, 0.6F, 1.4F));
                }
                DiaperLogic.give(player, out);
                DiaperLogic.play(player, MyMod.SOUND_CRINKLE.get(), 0.8F, 1.2F);
                DiaperLogic.say(player, Phrases.random("art_done", player.getRandom()));
                Milestones.award(player, "art", "done");
                com.iamababymod.entity.Story.set(player, "draw_diaper");
                return true;
            }
        }
        return false;
    }

    /** Сундучок в Стране снов. */
    static void treasure(ServerPlayer player, RandomSource random) {
        if (random.nextInt(LUCK) == 0) {
            find(player, random.nextBoolean() ? CLOUD : RAINBOW);
        }
    }

    public static void find(ServerPlayer player, String art) {
        DiaperLogic.give(player, put(new ItemStack(MyMod.DIAPER.get(), 2), art));
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.iamababymod.rare_" + art).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        DiaperLogic.play(player, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.8F);
        com.iamababymod.entity.Story.set(player, "dream_diaper");
        Milestones.award(player, "dream_diaper", art);
    }
}
