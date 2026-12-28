package com.iamababymod.item;

import com.iamababymod.diaper.DiaperLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class DiaperItem extends LookItem {
    public DiaperItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        boolean pants = com.iamababymod.diaper.DiaperDesign.pullUp(com.iamababymod.diaper.DiaperDesign.colorOf(stack), com.iamababymod.diaper.DiaperDesign.heroOf(stack));
        tooltip.add(net.minecraft.network.chat.Component.translatable(pants ? "item.iamababymod.diaper.pants" : "item.iamababymod.diaper.full").withStyle(net.minecraft.ChatFormatting.AQUA));
    }

    /** Свой рисунок виден в подсказке. */
    @Override
    public java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> getTooltipImage(ItemStack stack) {
        String art = com.iamababymod.diaper.DiaperArt.of(stack);
        return com.iamababymod.diaper.DiaperArt.drawn(art) ? java.util.Optional.of(new DrawingItem.Picture(new com.iamababymod.diaper.Drawing(art, ""))) : java.util.Optional.empty();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            DiaperLogic.applyDiaper(serverPlayer, serverPlayer, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer user && target instanceof ServerPlayer other) {
            DiaperLogic.applyDiaper(user, other, stack);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
