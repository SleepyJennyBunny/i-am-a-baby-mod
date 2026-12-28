package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.Drawing;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Готовый рисунок: ПКМ — посмотреть, няне — подарить, на холодильник — повесить. */
public class DrawingItem extends LoreItem {
    /** Подставляет MyModClient. */
    public static Consumer<Drawing> viewer = d -> {};

    /** Картинка в подсказке. */
    public record Picture(Drawing drawing) implements TooltipComponent {}

    public DrawingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Drawing drawing = stack.get(MyMod.DRAWING);
        if (level.isClientSide && drawing != null) {
            viewer.accept(drawing);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.ofNullable(stack.get(MyMod.DRAWING)).map(Picture::new);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Drawing drawing = stack.get(MyMod.DRAWING);
        if (drawing != null && !drawing.author().isEmpty()) {
            tooltip.add(Component.translatable("item.iamababymod.drawing.author", drawing.author()).withStyle(ChatFormatting.AQUA));
        }
    }
}
