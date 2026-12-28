package com.iamababymod.item;

import com.iamababymod.diaper.DiaperDesign;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Предмет, у которого есть рисунок или персонаж. */
public class LookItem extends LoreItem {
    public LookItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return DiaperDesign.name(super.getName(stack), stack);
    }
}
