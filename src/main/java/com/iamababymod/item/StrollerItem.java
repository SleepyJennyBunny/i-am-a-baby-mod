package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.StrollerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Сложенная коляска: ПКМ по земле — разложить ручкой к себе. */
public class StrollerItem extends Item {
    private final RockerBlock.Kind kind;

    public StrollerItem(RockerBlock.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            pos = pos.relative(context.getClickedFace());
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        StrollerEntity stroller = MyMod.STROLLER.get().create(level);
        if (stroller == null) {
            return InteractionResult.FAIL;
        }
        stroller.setKind(kind);
        stroller.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, context.getRotation(), 0);
        if (!level.noCollision(stroller)) {
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(stroller);
        level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 1.3F);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }
}
