package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class DiaperPackItem extends BlockItem {
    public static final int CAPACITY = 16;
    public static final int DEFAULT_COUNT = 8;

    public DiaperPackItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return DiaperDesign.name(super.getName(stack), stack);
    }

    public static int count(ItemStack stack) {
        return stack.getOrDefault(MyMod.DIAPER_COUNT, DEFAULT_COUNT);
    }

    /** Сколько сложенных подгузников видно в открытой пачке: от 1 до 4. */
    public static int fill(int count) {
        return count <= 2 ? 1 : count <= 5 ? 2 : count <= DEFAULT_COUNT ? 3 : 4;
    }

    /** ПКМ в воздух: достать один подгузник. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        int count = count(pack);
        if (!level.isClientSide && count > 0) {
            ItemStack diaper = DiaperDesign.like(new ItemStack(MyMod.DIAPER.get()), pack);
            if (count == 1) {
                pack.shrink(1);
            } else {
                pack.set(MyMod.DIAPER_COUNT, count - 1);
            }
            DiaperLogic.give(player, diaper);
            DiaperLogic.play(player, MyMod.SOUND_CRINKLE.get(), 0.6F, 1.1F);
        }
        return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
    }

    /** В инвентаре: ПКМ подгузником по пачке кладёт подгузники внутрь. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack pack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !(other.getItem() instanceof DiaperItem) || !slot.allowModification(player)) {
            return false;
        }
        int moved = Math.min(CAPACITY - count(pack), other.getCount());
        if (moved > 0 && DiaperDesign.sameLook(pack, other)) {
            pack.set(MyMod.DIAPER_COUNT, count(pack) + moved);
            other.shrink(moved);
            player.playSound(MyMod.SOUND_CRINKLE.get(), 0.6F, 1.1F);
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * count(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x7FC8F8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.iamababymod.pack_count", count(stack), CAPACITY).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.iamababymod.pack_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
