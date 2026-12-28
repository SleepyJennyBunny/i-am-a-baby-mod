package com.iamababymod.item;

import com.iamababymod.diaper.TightsLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Колготки: ПКМ надевает их в отдельную ячейку. */
public class TightsItem extends LookItem {
    public TightsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (TightsLogic.locked(player) && level.isClientSide) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer server && !TightsLogic.putOn(server, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
