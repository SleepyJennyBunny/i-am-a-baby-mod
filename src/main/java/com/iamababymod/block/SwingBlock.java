package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Качели. Сиденье и верёвочки рисует client/NurseryRenderer, само качание считает SeatEntity. */
public class SwingBlock extends NurseryBlock {
    public static final MapCodec<SwingBlock> CODEC = simpleCodec(SwingBlock::new);

    public SwingBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 16, 16));
    }

    @Override
    protected MapCodec<SwingBlock> codec() {
        return CODEC;
    }

    /** Сквозь качели можно пройти: иначе няне не подступиться. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && SeatEntity.sit(server, pos, state)) {
            DiaperLogic.say(server, Phrases.random("swing_start", server.getRandom()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
