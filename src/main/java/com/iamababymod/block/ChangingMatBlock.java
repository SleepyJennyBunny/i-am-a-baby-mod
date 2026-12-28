package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.diaper.MatLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Пеленальный коврик: игрок сам меняет себе подгузник, прямо поверх одежды и с большой вознёй. */
public class ChangingMatBlock extends CozyBlock {
    public static final MapCodec<ChangingMatBlock> CODEC = simpleCodec(ChangingMatBlock::new);

    public ChangingMatBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 2, 16));
    }

    @Override
    protected MapCodec<ChangingMatBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            MatLogic.start(server, pos, state.getValue(FACING).toYRot());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
