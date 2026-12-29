package com.iamababymod.compat;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> implements ItemLike {
    public DeferredItem(Supplier<? extends T> value) {
        super(value);
    }

    @Override
    public Item asItem() {
        return get();
    }
}
