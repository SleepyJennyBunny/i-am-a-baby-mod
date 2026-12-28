package com.iamababymod.diaper;

import com.mojang.serialization.Codec;
import com.iamababymod.MyMod;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

/** Внешний вид предметов: рисунок по оттенку красителя или персонаж со своей формой. */
public final class DiaperDesign {
    /** Порядок совпадает со списком LOOKS в tools/gen_data.py. Первые 8 зависят от краски, остальные — персонажи. */
    public enum Pattern implements StringRepresentable {
        CLOUDS, HEARTS, STARS, DOTS, DUCKS, BEARS, LEAVES, MOONS,
        BUNNY(0xF9A9C8, "frill", 10, 7.5, 8, Items.CARROT),
        KITTY(0xFFC49C, "pants", 11, 8, 8, Items.COD),
        PANDA(0xB7E3AE, "tape", 12, 8, 9, Items.BAMBOO),
        PENGUIN(0x9CD2F5, "pants", 10, 9.5, 8, Items.SNOWBALL),
        WHALE(0x7FB6EE, "night", 12, 7.5, 9, Items.KELP),
        UNICORN(0xDDBBF5, "frill", 10, 8, 8, Items.PINK_PETALS),
        DINO(0x9BE0BE, "pants", 11, 8, 8, Items.FERN),
        ASTRO(0x93A9EA, "night", 12, 9.5, 8, Items.AMETHYST_SHARD),
        STRAWBERRY(0xFF9DB2, "frill", 10, 8, 8, Items.SWEET_BERRIES),
        OCTOPUS(0xE7ADE6, "tape", 12, 8, 9, Items.INK_SAC);

        public static final Codec<Pattern> CODEC = StringRepresentable.fromEnum(Pattern::values);
        public static final IntFunction<Pattern> BY_ID = ByIdMap.continuous(Pattern::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
        public static final List<Pattern> HEROES = Stream.of(values()).filter(Pattern::isHero).toList();

        public final int tint;
        /** Фасон: tape — на липучках, pants — трусики, frill — с рюшами, night — ночной. */
        public final String cut;
        /** Размеры пачки в пикселях. */
        public final double width, height, depth;
        /** Что положить на верстак рядом с предметом, чтобы на нём поселился персонаж. */
        @Nullable
        public final Item ingredient;

        Pattern() {
            this(DiaperData.WHITE, "tape", 10, 9, 8, null);
        }

        Pattern(int tint, String cut, double width, double height, double depth, @Nullable Item ingredient) {
            this.tint = tint;
            this.cut = cut;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.ingredient = ingredient;
        }

        public boolean isHero() {
            return ingredient != null;
        }

        /** Значение для предиката модели предмета: от 0 до 1. */
        public float modelValue() {
            return ordinal() / (values().length - 1.0F);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("design.iamababymod." + getSerializedName());
        }
    }

    private DiaperDesign() {}

    public static Pattern pattern(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        if (max == 0 || delta / max < 0.2F) {
            return Pattern.CLOUDS;
        }
        float hue;
        if (max == r) {
            hue = (g - b) / delta;
        } else if (max == g) {
            hue = 2 + (b - r) / delta;
        } else {
            hue = 4 + (r - g) / delta;
        }
        hue = (hue * 60 + 360) % 360;
        if (hue >= 292 || hue < 15) {
            return Pattern.HEARTS;
        }
        if (hue < 70) {
            // Тёмный оранжевый — это коричневый
            return max < 175 ? Pattern.BEARS : hue < 40 ? Pattern.DOTS : Pattern.DUCKS;
        }
        return hue < 170 ? Pattern.LEAVES : hue < 255 ? Pattern.STARS : Pattern.MOONS;
    }

    /** Трусики держат меньше: полноценный намокает в полтора раза медленнее, а «Мокро» приходит вдвое позже. */
    public static boolean pullUp(int rgb, @Nullable Pattern hero) {
        return pattern(rgb, hero).cut.equals("pants");
    }

    /** Рисунок с учётом персонажа: он важнее оттенка. */
    public static Pattern pattern(int rgb, @Nullable Pattern hero) {
        return hero != null ? hero : pattern(rgb);
    }

    public static Pattern pattern(ItemStack stack) {
        return pattern(colorOf(stack), heroOf(stack));
    }

    /** Цвет для отрисовки: персонаж без краски приходит в своём цвете. */
    public static int tint(int rgb, @Nullable Pattern hero) {
        return hero != null && rgb == DiaperData.WHITE ? 0xFF000000 | hero.tint : soft(rgb);
    }

    /** Цвет для отрисовки, непрозрачный и чуть мягче красителя: на ткани и плёнке он выглядит нежнее. */
    public static int soft(int rgb) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int c = rgb >> shift & 255;
            out = out << 8 | c + (255 - c) * 22 / 100;
        }
        return out;
    }

    /** Цвет предмета как 0xRRGGBB или -1, если он не покрашен. */
    public static int colorOf(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed == null ? DiaperData.WHITE : dyed.rgb() & 0xFFFFFF;
    }

    @Nullable
    public static Pattern heroOf(ItemStack stack) {
        Pattern hero = stack.get(MyMod.DESIGN);
        return hero != null && hero.isHero() ? hero : null;
    }

    public static boolean sameLook(ItemStack a, ItemStack b) {
        return colorOf(a) == colorOf(b) && heroOf(a) == heroOf(b) && DiaperArt.of(a).equals(DiaperArt.of(b));
    }

    public static ItemStack withColor(ItemStack stack, int color) {
        if (color != DiaperData.WHITE) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
        }
        return stack;
    }

    public static ItemStack withLook(ItemStack stack, int color, @Nullable Pattern hero) {
        if (hero != null) {
            stack.set(MyMod.DESIGN, hero);
        }
        return withColor(stack, color);
    }

    /** Такой же вид, как у другого предмета. */
    public static ItemStack like(ItemStack stack, ItemStack source) {
        return withLook(stack, colorOf(source), heroOf(source));
    }

    /** Название краски, если предмет покрашен ровно одним красителем. */
    @Nullable
    public static DyeColor dyeOf(int rgb) {
        for (DyeColor dye : DyeColor.values()) {
            int c = dye.getTextureDiffuseColor();
            if (Math.abs((c >> 16 & 255) - (rgb >> 16 & 255)) <= 2 && Math.abs((c >> 8 & 255) - (rgb >> 8 & 255)) <= 2 && Math.abs((c & 255) - (rgb & 255)) <= 2) {
                return dye;
            }
        }
        return null;
    }

    /** «Подгузник «Зайка Пуфи»»: у каждого вида своё имя, по нему же работает поиск. */
    public static Component name(Component base, ItemStack stack) {
        String art = DiaperArt.of(stack);
        return Component.translatable("item.iamababymod.named", base, art.isEmpty() ? pattern(stack).title() : Component.translatable("art.iamababymod." + DiaperArt.kind(art)));
    }
}
