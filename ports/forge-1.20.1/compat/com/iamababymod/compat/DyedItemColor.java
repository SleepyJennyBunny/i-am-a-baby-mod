package com.iamababymod.compat;

import java.util.List;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

public record DyedItemColor(int rgb, boolean showInTooltip) {
    public static ItemStack applyDyes(ItemStack stack, List<DyeItem> dyes) {
        return DyeableLeatherItem.dyeArmor(stack, dyes);
    }
}
