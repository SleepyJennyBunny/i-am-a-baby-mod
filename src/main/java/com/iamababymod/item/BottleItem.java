package com.iamababymod.item;

import com.iamababymod.diaper.DiaperDesign;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Бутылочка: обычная или с персонажем. */
public class BottleItem extends LoreItem {
    public BottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return DiaperDesign.heroOf(stack) == null ? super.getName(stack) : DiaperDesign.name(super.getName(stack), stack);
    }
}
