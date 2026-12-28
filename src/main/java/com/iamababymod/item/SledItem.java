package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.block.Look;
import com.iamababymod.entity.SledEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Санки: ПКМ по земле, и они стоят носом туда, куда смотришь. */
public class SledItem extends Item {
    private final Look look;

    public SledItem(Look look, Properties properties) {
        super(properties);
        this.look = look;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).getCollisionShape(level, pos).max(net.minecraft.core.Direction.Axis.Y) > 0.5) {
            pos = pos.relative(context.getClickedFace());
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        SledEntity sled = MyMod.SLED.get().create(level);
        if (sled == null) {
            return InteractionResult.FAIL;
        }
        sled.setLook(look);
        double floor = Math.max(0, level.getBlockState(pos).getCollisionShape(level, pos).max(net.minecraft.core.Direction.Axis.Y));
        sled.moveTo(pos.getX() + 0.5, pos.getY() + floor, pos.getZ() + 0.5, context.getRotation(), 0);
        if (!level.noCollision(sled)) {
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(sled);
        level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 1.4F);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iamababymod.sled.desc").withStyle(ChatFormatting.GRAY));
    }
}
