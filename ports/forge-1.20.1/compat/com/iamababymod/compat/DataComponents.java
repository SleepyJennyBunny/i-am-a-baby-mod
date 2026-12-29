package com.iamababymod.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Обычные компоненты игры, которые нужны моду, в виде тегов 1.20.1. */
public final class DataComponents {
    private DataComponents() {}

    public static final Supplier<DataComponentType<DyedItemColor>> DYED_COLOR = of(new DataComponentType<>() {
        @Override
        public DyedItemColor read(ItemStack stack) {
            CompoundTag display = stack.getTagElement("display");
            return display == null || !display.contains("color", Tag.TAG_ANY_NUMERIC) ? null : new DyedItemColor(display.getInt("color"), true);
        }

        @Override
        public void write(ItemStack stack, DyedItemColor value) {
            stack.getOrCreateTagElement("display").putInt("color", value.rgb());
        }

        @Override
        public void clear(ItemStack stack) {
            CompoundTag display = stack.getTagElement("display");
            if (display != null) {
                display.remove("color");
            }
        }
    });

    public static final Supplier<DataComponentType<ItemContainerContents>> CONTAINER = of(new DataComponentType<>() {
        @Override
        public ItemContainerContents read(ItemStack stack) {
            if (stack.getTag() == null || !stack.getTag().contains("Items", Tag.TAG_LIST)) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (Tag tag : stack.getTag().getList("Items", Tag.TAG_COMPOUND)) {
                items.add(ItemStack.of((CompoundTag) tag));
            }
            return new ItemContainerContents(items);
        }

        @Override
        public void write(ItemStack stack, ItemContainerContents value) {
            ListTag list = new ListTag();
            value.items().forEach(item -> list.add(item.save(new CompoundTag())));
            stack.getOrCreateTag().put("Items", list);
        }

        @Override
        public void clear(ItemStack stack) {
            stack.removeTagKey("Items");
        }
    });

    public static final Supplier<DataComponentType<ItemLore>> LORE = of(new DataComponentType<>() {
        @Override
        public ItemLore read(ItemStack stack) {
            CompoundTag display = stack.getTagElement("display");
            if (display == null || !display.contains("Lore", Tag.TAG_LIST)) {
                return null;
            }
            List<Component> lines = new ArrayList<>();
            for (Tag tag : display.getList("Lore", Tag.TAG_STRING)) {
                lines.add(Component.Serializer.fromJson(tag.getAsString()));
            }
            return new ItemLore(lines);
        }

        @Override
        public void write(ItemStack stack, ItemLore value) {
            ListTag list = new ListTag();
            value.lines().forEach(line -> list.add(StringTag.valueOf(Component.Serializer.toJson(line))));
            stack.getOrCreateTagElement("display").put("Lore", list);
        }

        @Override
        public void clear(ItemStack stack) {
            CompoundTag display = stack.getTagElement("display");
            if (display != null) {
                display.remove("Lore");
            }
        }
    });

    private static <T> Supplier<DataComponentType<T>> of(DataComponentType<T> type) {
        return () -> type;
    }
}
