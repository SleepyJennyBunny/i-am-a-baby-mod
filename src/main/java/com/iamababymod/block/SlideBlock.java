package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Горка: лесенка сзади, спуск вперёд. Щелчок — забраться и съехать. */
public class SlideBlock extends NurseryBlock {
    public static final MapCodec<SlideBlock> CODEC = simpleCodec(SlideBlock::new);

    public SlideBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 15.9, 16));
    }

    @Override
    protected MapCodec<SlideBlock> codec() {
        return CODEC;
    }

    /** Свободен ли спуск. */
    public static boolean clear(Level level, BlockPos pos, Direction front) {
        for (BlockPos p : new BlockPos[] {pos.relative(front), pos.relative(front, 2), pos.relative(front).above(), pos.above(), pos.above(2)}) {
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            if (!clear(level, pos, state.getValue(FACING))) {
                DiaperLogic.say(server, Phrases.random("slide_blocked", server.getRandom()));
            } else {
                SeatEntity.sit(server, pos, state);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
