package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/** Все предметы мода во всех видах: для вкладки творческого режима, поиска и книжки-каталога. */
public final class Catalog {
    public enum Section {
        DIAPERS, PACKS, PACIFIERS, BOTTLES, CLOTHES, COZY;

        public Component title() {
            return Component.translatable("catalog.iamababymod." + name().toLowerCase(Locale.ROOT));
        }

        public List<ItemStack> items() {
            List<ItemStack> out = new ArrayList<>();
            switch (this) {
                case DIAPERS -> {
                    looks(MyMod.DIAPER.get(), out::add);
                    looks(MyMod.USED_DIAPER.get(), out::add);
                }
                case PACKS -> looks(MyMod.DIAPER_PACK.get(), out::add);
                case PACIFIERS -> {
                    looks(MyMod.PACIFIER.get(), out::add);
                    looks(MyMod.TEETHER.get(), out::add);
                }
                case BOTTLES -> {
                    heroes(MyMod.BABY_BOTTLE.get(), out::add);
                    heroes(MyMod.EMPTY_BABY_BOTTLE.get(), out::add);
                }
                case CLOTHES -> {
                    looks(MyMod.BODYSUIT.get(), out::add);
                    looks(MyMod.TUTU.get(), out::add);
                    looks(MyMod.TIGHTS.get(), out::add);
                    looks(MyMod.SUNDRESS.get(), out::add);
                    looks(MyMod.OVERALLS.get(), out::add);
                    looks(MyMod.WARM_HAT.get(), out::add);
                    looks(MyMod.RUBBER_BOOTS.get(), out::add);
                }
                case COZY -> {
                    looks(MyMod.RATTLE.get(), out::add);
                    out.add(new ItemStack(MyMod.TEDDY_ITEM.get()));
                    out.add(new ItemStack(MyMod.NIGHT_LIGHT_ITEM.get()));
                    out.add(new ItemStack(MyMod.PILLOW.get()));
                    out.add(new ItemStack(MyMod.CUSHION_ITEM.get()));
                    out.add(new ItemStack(MyMod.BLANKET_ITEM.get()));
                    MyMod.SWADDLES.values().forEach(swaddle -> out.add(new ItemStack(swaddle.get())));
                    out.add(new ItemStack(MyMod.DREAM_CLOUD_ITEM.get()));
                    out.add(new ItemStack(MyMod.DREAM_STAR.get()));
                    out.add(BraceletItem.with(BraceletItem.ALL));
                    out.add(new ItemStack(MyMod.BUNNY_BUTTON.get()));
                    MyMod.CRIB_ITEMS.values().forEach(crib -> out.add(new ItemStack(crib.get())));
                    out.add(new ItemStack(MyMod.MOBILE.get()));
                    out.add(new ItemStack(MyMod.CHANGING_MAT_ITEM.get()));
                    out.add(new ItemStack(MyMod.PLAYPEN_ITEM.get()));
                    out.add(new ItemStack(MyMod.JUMPER_ITEM.get()));
                    out.add(new ItemStack(MyMod.HIGH_CHAIR_ITEM.get()));
                    out.add(new ItemStack(MyMod.SWING_ITEM.get()));
                    out.add(new ItemStack(MyMod.SLIDE_ITEM.get()));
                    out.add(new ItemStack(MyMod.SANDBOX_ITEM.get()));
                    out.add(new ItemStack(MyMod.CAROUSEL_ITEM.get()));
                    MyMod.KITE_ITEMS.values().forEach(kite -> out.add(new ItemStack(kite.get())));
                    MyMod.SLED_ITEMS.values().forEach(sled -> out.add(new ItemStack(sled.get())));
                    out.add(new ItemStack(MyMod.SNOWMAN_ITEM.get()));
                    out.add(new ItemStack(MyMod.ALBUM.get()));
                    out.add(new ItemStack(MyMod.DIARY.get()));
                    out.add(new ItemStack(MyMod.STICKERS.get()));
                    out.add(new ItemStack(MyMod.CRAYONS.get()));
                    out.add(new com.iamababymod.diaper.Drawing(com.iamababymod.diaper.Drawing.HOUSE, "").stack());
                    out.add(new ItemStack(MyMod.DOLLHOUSE_ITEM.get()));
                    out.add(new ItemStack(MyMod.FRIDGE_ITEM.get()));
                    out.add(new ItemStack(MyMod.TV_ITEM.get()));
                    MyMod.HOME_ITEMS.values().forEach(home -> out.add(new ItemStack(home.get())));
                    out.add(new ItemStack(MyMod.BIRTHDAY_CAKE_ITEM.get()));
                    out.add(new ItemStack(MyMod.GIFT_BOX.get()));
                    out.add(new ItemStack(MyMod.SOCK.get()));
                    MyMod.ROCKER_ITEMS.values().forEach(rocker -> out.add(new ItemStack(rocker.get())));
                    MyMod.STROLLER_ITEMS.values().forEach(stroller -> out.add(new ItemStack(stroller.get())));
                    out.add(new ItemStack(MyMod.SEMOLINA.get()));
                    out.add(new ItemStack(MyMod.PANCAKES.get()));
                    out.add(new ItemStack(MyMod.BABY_POWDER.get()));
                    out.add(new ItemStack(MyMod.CHEEK_CREAM.get()));
                    out.add(new ItemStack(MyMod.CATALOG.get()));
                    out.add(new ItemStack(MyMod.NANNY_EGG.get()));
                }
            }
            return out;
        }
    }

    private Catalog() {}

    /** Сначала персонажи, потом обычный предмет и все краски, кроме белой: она не отличается от обычного. */
    private static void looks(Item item, Consumer<ItemStack> out) {
        for (Pattern hero : Pattern.HEROES) {
            out.accept(DiaperDesign.withLook(new ItemStack(item), -1, hero));
        }
        out.accept(new ItemStack(item));
        for (DyeColor dye : DyeColor.values()) {
            if (dye != DyeColor.WHITE) {
                out.accept(dyed(item, dye));
            }
        }
    }

    /** Ровно тот же предмет, что получается на верстаке, чтобы они складывались в стопку. */
    private static ItemStack dyed(Item item, DyeColor dye) {
        ItemStack crafted = DyedItemColor.applyDyes(new ItemStack(MyMod.DIAPER.get()), List.of(DyeItem.byColor(dye)));
        return DiaperDesign.withColor(new ItemStack(item), DiaperDesign.colorOf(crafted));
    }

    private static void heroes(Item item, Consumer<ItemStack> out) {
        out.accept(new ItemStack(item));
        for (Pattern hero : Pattern.HEROES) {
            out.accept(DiaperDesign.withLook(new ItemStack(item), -1, hero));
        }
    }

    public static void all(Consumer<ItemStack> out) {
        out.accept(new ItemStack(MyMod.CATALOG.get()));
        for (Section section : Section.values()) {
            section.items().stream().filter(s -> !s.is(MyMod.CATALOG)).forEach(out);
        }
    }

    /** Строка «откуда взять»: рецепт предмета, потом персонаж или краска. */
    public static List<Component> howTo(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        out.add(Component.translatable("catalog.iamababymod.how." + id));
        Pattern hero = DiaperDesign.heroOf(stack);
        DyeColor dye = DiaperDesign.dyeOf(DiaperDesign.colorOf(stack));
        String art = com.iamababymod.diaper.DiaperArt.of(stack);
        if (!art.isEmpty()) {
            return List.of(Component.translatable("catalog.iamababymod.art." + com.iamababymod.diaper.DiaperArt.kind(art)));
        }
        if (!stack.is(MyMod.USED_DIAPER)) {
            if (hero != null) {
                out.add(Component.translatable("catalog.iamababymod.hero", hero.ingredient.getDescription()));
            } else if (dye != null && DiaperDesign.colorOf(stack) != -1) {
                out.add(Component.translatable("catalog.iamababymod.dye", DyeItem.byColor(dye).getDescription()));
            }
        }
        return out;
    }

    /** Общие строки подсказки для всех предметов мода. */
    public static void tooltip(ItemStack stack, Consumer<Component> out) {
        Pattern hero = DiaperDesign.heroOf(stack);
        int color = DiaperDesign.colorOf(stack);
        DyeColor dye = color == -1 ? null : DiaperDesign.dyeOf(color);
        if (dye != null) {
            out.accept(Component.translatable("tooltip.iamababymod.color", Component.translatable("color.minecraft." + dye.getName())).withStyle(ChatFormatting.GRAY));
        }
        if (hero != null && (stack.is(MyMod.DIAPER) || stack.is(MyMod.DIAPER_PACK))) {
            out.accept(Component.translatable("tooltip.iamababymod.cut", Component.translatable("cut.iamababymod." + hero.cut)).withStyle(ChatFormatting.GRAY));
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        out.accept(Component.translatable("joke.iamababymod." + id).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        if (stack.getItem() instanceof LookItem || stack.is(MyMod.DIAPER_PACK) || hero != null) {
            String art = com.iamababymod.diaper.DiaperArt.of(stack);
            out.accept(Component.translatable(art.isEmpty() ? "joke.iamababymod.design." + DiaperDesign.pattern(stack).getSerializedName() : "joke.iamababymod.art." + com.iamababymod.diaper.DiaperArt.kind(art)).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        out.accept(Component.translatable("tooltip.iamababymod.mod").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
    }
}
