package com.iamababymod.item;

import com.iamababymod.diaper.Drawing;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Коробка мелков: ПКМ — рисовать. На каждый рисунок уходит лист бумаги. */
public class CrayonsItem extends LoreItem {
    /** Подставляет MyModClient. */
    public static it.unimi.dsi.fastutil.booleans.BooleanConsumer opener = diaper -> {};

    public CrayonsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            boolean diaper = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).getItem() instanceof DiaperItem;
            if (diaper || Drawing.hasPaper(player)) {
                opener.accept(diaper);
            } else {
                player.displayClientMessage(Component.translatable("message.iamababymod.no_paper"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
