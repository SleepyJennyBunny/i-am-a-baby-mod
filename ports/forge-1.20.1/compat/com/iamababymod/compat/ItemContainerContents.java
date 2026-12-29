package com.iamababymod.compat;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;

public record ItemContainerContents(List<ItemStack> items) {
    public static final ItemContainerContents EMPTY = new ItemContainerContents(List.of());

    public static ItemContainerContents fromItems(List<ItemStack> items) {
        return new ItemContainerContents(items.stream().map(ItemStack::copy).toList());
    }

    public Stream<ItemStack> nonEmptyStream() {
        return items.stream().filter(s -> !s.isEmpty()).map(ItemStack::copy);
    }
}
