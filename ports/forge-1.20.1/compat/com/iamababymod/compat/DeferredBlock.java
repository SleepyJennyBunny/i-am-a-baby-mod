package com.iamababymod.compat;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T> implements ItemLike {
    final String name;

    public DeferredBlock(String name, Supplier<? extends T> value) {
        super(value);
        this.name = name;
    }

    @Override
    public Item asItem() {
        return get().asItem();
    }
}
