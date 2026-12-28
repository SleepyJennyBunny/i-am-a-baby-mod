package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Прыгунки: пробел в такт приземлению — прыжки всё выше (SeatEntity). */
public class JumperBlock extends NurseryBlock {
    public static final MapCodec<JumperBlock> CODEC = simpleCodec(JumperBlock::new);

    public JumperBlock(Properties properties) {
        super(properties, box(0, 0, 0, 16, 14, 16));
    }

    @Override
    protected MapCodec<JumperBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            if (SeatEntity.headroom(level, pos) <= 0) {
                DiaperLogic.say(server, Phrases.random("jumper_low", server.getRandom()));
            } else if (SeatEntity.sit(server, pos, state)) {
                DiaperLogic.say(server, Phrases.random("jumper_start", server.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
